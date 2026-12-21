package osmiumpvp.healtiming;

import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;
import osmiumpvp.saturation.Saturation;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.ToIntFunction;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

/**
 * Heal Timing: a small outline icon next to the crosshair when now is a good moment to eat, eat a golden apple or a
 * notch apple, or throw a healing potion. It watches your health, absorption, hunger, saturation and how fast you've
 * been losing health, and which of those items you carry (hotbar/offhand ready, or only in the inventory, which is
 * suggested a bit earlier and drawn half see-through since it needs swapping in first).
 */
public class HealTiming {
	public enum Kind {
		FOOD, GOLDEN_APPLE, NOTCH_APPLE, POTION
	}

	/** What to use, whether it is only in the inventory, and whether it is only needed in a moment (drawn blinking). */
	public record Advice(Kind kind, boolean inInventory, boolean early) {
	}

	private record Hit(int tick, float amount) {
	}

	/** Damage this recent counts as being in a fight. */
	private static final int FIGHT_TICKS = 120;
	/** Damage per second is averaged over this long. */
	private static final int RATE_TICKS = 80;
	/** Food that hurts or teleports you: never suggested. */
	private static final Set<Item> BAD_FOOD = Set.of(Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH,
			Items.CHICKEN, Items.CHORUS_FRUIT, Items.SUSPICIOUS_STEW, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE);

	private static final List<Hit> hits = new ArrayList<>();
	/** Saturation over the last two seconds, oldest first, to see how fast it is running out. */
	private static final java.util.ArrayDeque<Float> saturations = new java.util.ArrayDeque<>();
	private static int ticks;
	private static float lastTotal = -1;
	private static Advice advice;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.healtiming.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
			tick(mc);
		});
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "healtiming"), (g, delta) -> draw(g));
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** The icon being shown right now, or null. */
	public static Advice advice() {
		return advice;
	}

	private static void tick(Minecraft mc) {
		ticks++;
		Player p = mc.player;
		if (p == null || !p.isAlive()) {
			hits.clear();
			saturations.clear();
			lastTotal = -1;
			advice = null;
			return;
		}
		float total = p.getHealth() + p.getAbsorptionAmount();
		if (lastTotal >= 0 && total < lastTotal - 0.01f) {
			hits.add(new Hit(ticks, lastTotal - total));
		}
		lastTotal = total;
		hits.removeIf(h -> ticks - h.tick() > FIGHT_TICKS);
		saturations.addLast(Saturation.saturation(p));
		if (saturations.size() > 40) {
			saturations.removeFirst();
		}
		advice = enabled() ? advise(p) : null;
	}

	/**
	 * Picks what to use now, or null if nothing is worth using yet. Failing that, looks {@code Settings.warnEarly}
	 * seconds ahead (health and saturation still dropping as fast as lately) and returns that as an early warning, so
	 * there's time to switch to the item and eat it.
	 */
	static Advice advise(Player p) {
		Settings s = Settings.get();
		if (p.isSpectator() || p.getAbilities().invulnerable || p.isUsingItem() && heals(p, p.getUseItem())) {
			return null;
		}
		float lost = 0;
		for (Hit h : hits) {
			if (ticks - h.tick() <= RATE_TICKS) {
				lost += h.amount();
			}
		}
		float damagePerSecond = lost / (RATE_TICKS / 20f);
		float saturation = Saturation.saturation(p);
		float saturationPerSecond = saturations.isEmpty() ? 0 : Math.max(0, (saturations.peekFirst() - saturation) / (saturations.size() / 20f));
		Advice now = decide(p, p.getHealth(), p.getAbsorptionAmount(), saturation, damagePerSecond);
		if (now != null || s.warnEarly <= 0 || hits.isEmpty() && saturationPerSecond == 0) {
			return now;
		}
		float t = s.warnEarly;
		float damage = damagePerSecond * t;
		float absorption = Math.max(0, p.getAbsorptionAmount() - damage);
		float health = p.getHealth() - Math.max(0, damage - p.getAbsorptionAmount());
		Advice soon = decide(p, health, absorption, Math.max(0, saturation - saturationPerSecond * t), damagePerSecond);
		return soon == null ? null : new Advice(soon.kind(), soon.inInventory(), true);
	}

	/** What to use with this much health, absorption and saturation, or null. */
	private static Advice decide(Player p, float health, float absorption, float saturation, float damagePerSecond) {
		Settings s = Settings.get();
		float missing = p.getMaxHealth() - health;
		int food = p.getFoodData().getFoodLevel();
		boolean fighting = !hits.isEmpty();
		float secondsLeft = damagePerSecond > 0 ? (health + absorption) / damagePerSecond : Float.MAX_VALUE;
		// Items in the hotbar are used when it gets dangerous; inventory ones a little before, as they need swapping in.
		boolean danger = fighting && (health <= s.dangerHealth || secondsLeft < 3);
		boolean dangerSoon = fighting && (health <= s.dangerHealth + 4 || secondsLeft < 5);

		Found potion = s.potion ? find(p, HealTiming::potionHeal) : null;
		Found notch = s.notchApple && absorption < 8 ? find(p, st -> st.is(Items.ENCHANTED_GOLDEN_APPLE) ? 1 : 0) : null;
		Found golden = s.goldenApple && absorption < 2 && !regenerating(p) ? find(p, st -> st.is(Items.GOLDEN_APPLE) ? 1 : 0) : null;

		// About to die: whatever heals fastest. Potions are instant, notch apples give the most.
		for (Found f : new Found[] {potion, notch, golden}) {
			if (f != null && (f.ready ? danger : dangerSoon)) {
				return f.advice(f == potion ? Kind.POTION : f == notch ? Kind.NOTCH_APPLE : Kind.GOLDEN_APPLE);
			}
		}
		if (fighting) {
			// Not dying yet: a potion once it heals fully (nothing wasted), a golden apple once its regen has something to heal.
			if (potion != null && missing >= potion.value) {
				return potion.advice(Kind.POTION);
			}
			if (golden != null && missing >= 4) {
				return golden.advice(Kind.GOLDEN_APPLE);
			}
		}

		if (!s.food || food >= 20) {
			return null;
		}
		boolean hurt = missing > 0;
		// Healing needs 18+ hunger, and the fast kind needs 20 plus saturation: refill as soon as it stops.
		boolean healingStopped = hurt && (food < 18 || saturation < 1);
		// Otherwise eat once the bar has room for the whole item, so none of it is wasted. Below 7 you can't sprint.
		if (food <= 6 || healingStopped) {
			Found any = find(p, st -> edible(p, st) == null ? 0 : 1);
			return any == null ? null : any.advice(Kind.FOOD);
		}
		int room = 20 - food;
		Found fits = food < 18 ? find(p, st -> {
			FoodProperties f = edible(p, st);
			return f != null && f.nutrition() <= room ? 1 : 0;
		}) : null;
		return fits == null ? null : fits.advice(Kind.FOOD);
	}

	/** A suitable item: whether one is in the hotbar/offhand, and the best value found there (or in the inventory if none is). */
	private record Found(boolean ready, int value) {
		Advice advice(Kind kind) {
			return new Advice(kind, !ready, false);
		}
	}

	/** Hotbar and offhand first; the rest of the inventory only if allowed. {@code value} is 0 for items that don't count. */
	private static Found find(Player p, ToIntFunction<ItemStack> value) {
		int best = 0;
		for (int i = 0; i < 9; i++) {
			best = Math.max(best, value.applyAsInt(p.getInventory().getItem(i)));
		}
		best = Math.max(best, value.applyAsInt(p.getOffhandItem()));
		if (best > 0) {
			return new Found(true, best);
		}
		if (!Settings.get().inventory) {
			return null;
		}
		for (int i = 9; i < 36; i++) {
			best = Math.max(best, value.applyAsInt(p.getInventory().getItem(i)));
		}
		return best > 0 ? new Found(false, best) : null;
	}

	/** Health an Instant Health potion gives (splash or drinkable), or 0. */
	static int potionHeal(ItemStack stack) {
		if (!stack.is(Items.SPLASH_POTION) && !stack.is(Items.POTION)) {
			return 0;
		}
		PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
		int heal = 0;
		if (contents != null) {
			for (MobEffectInstance e : contents.getAllEffects()) {
				if (e.getEffect().equals(MobEffects.INSTANT_HEALTH)) {
					heal = Math.max(heal, 4 << Math.min(e.getAmplifier(), 4));
				}
			}
		}
		return heal;
	}

	private static FoodProperties edible(Player p, ItemStack stack) {
		FoodProperties food = stack.get(DataComponents.FOOD);
		return food == null || BAD_FOOD.contains(stack.getItem()) || !p.canEat(food.canAlwaysEat()) ? null : food;
	}

	/** Whether this item is one that Heal Timing suggests (so nothing is shown while you're using it). */
	private static boolean heals(Player p, ItemStack stack) {
		return potionHeal(stack) > 0 || stack.is(Items.GOLDEN_APPLE) || stack.is(Items.ENCHANTED_GOLDEN_APPLE) || stack.get(DataComponents.FOOD) != null;
	}

	/** Regeneration II or better with more than two seconds left: a golden apple would only refresh it. */
	private static boolean regenerating(Player p) {
		MobEffectInstance regen = p.getEffect(MobEffects.REGENERATION);
		return regen != null && regen.getAmplifier() >= 1 && regen.getDuration() > 40;
	}

	/** Next to the crosshair, only in first person like the crosshair itself, and not while a screen is open. */
	private static void draw(GuiGraphicsExtractor g) {
		Minecraft mc = Minecraft.getInstance();
		Advice a = advice;
		if (a == null || mc.player == null || mc.gui.screen() != null || mc.gui.hud.isHidden() || !mc.options.getCameraType().isFirstPerson()) {
			return;
		}
		Settings s = Settings.get();
		float size = 16 * s.scale;
		float cx = g.guiWidth() / 2f;
		float cy = g.guiHeight() / 2f;
		float x = switch (s.side) {
			case RIGHT -> cx + 9;
			case LEFT -> cx - 9 - size;
			case BELOW -> cx - size / 2;
		};
		float y = s.side == Settings.Side.BELOW ? cy + 20 : cy - size / 2;
		// Half see-through for items still in the inventory; pulsing while it's only an early warning.
		float alpha = a.inInventory() ? 0.5f : 1f;
		if (a.early()) {
			alpha *= 0.3f + 0.7f * (0.5f + 0.5f * (float) Math.cos(System.currentTimeMillis() % 500 / 500.0 * 2 * Math.PI));
		}
		Icons.draw(g, a.kind(), Icons.of(a.kind()), Math.round(x), Math.round(y), size, s.textureColors, alpha);
	}
}
