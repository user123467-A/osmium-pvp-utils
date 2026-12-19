package osmiumpvp.potiontimer;

import osmiumpvp.common.Hud;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Potion timers: a movable HUD box listing your active effects with the time each has left
 * (the vanilla icons in the top-right don't say). Optionally hides the vanilla icons.
 */
public class PotionTimer {
	private static final int ROW = 11;
	private static final int PAD = 2;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.potiontimer.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Hud.add("Potion Timers", PotionTimer::enabled, () -> Settings.get().hud, PotionTimer::spot, PotionTimer::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "potiontimer"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.gui.hud.isHidden() || Hud.editing()) {
				return;
			}
			List<MobEffectInstance> effects = new ArrayList<>(mc.player.getActiveEffects());
			if (!effects.isEmpty()) {
				Hud.draw(g, Settings.get().hud, PotionTimer::spot, content(effects, mc.player.tickCount));
			}
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Whether the vanilla effect icons in the top-right corner should be hidden. */
	public static boolean hideVanilla() {
		return enabled() && Settings.get().hideVanilla;
	}

	/** Default spot: top-right, under the vanilla icons unless those are hidden. */
	static int[] spot(int sw, int sh, int w, int h) {
		return new int[] {sw - w - 2, Settings.get().hideVanilla ? 2 : 54};
	}

	/** What the box looks like with some example effects, for the move screen. */
	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		List<MobEffectInstance> effects = mc.player == null ? List.of() : new ArrayList<>(mc.player.getActiveEffects());
		if (effects.isEmpty()) {
			effects = List.of(new MobEffectInstance(MobEffects.STRENGTH, 20 * 95, 1), new MobEffectInstance(MobEffects.SPEED, 20 * 170, 1),
					new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 20 * 470, 0), new MobEffectInstance(MobEffects.SLOWNESS, 20 * 7, 3));
		}
		return content(new ArrayList<>(effects), mc.player == null ? 0 : mc.player.tickCount);
	}

	/** The text of one row, e.g. "Strength II 1:35". */
	public static String name(MobEffectInstance e) {
		String name = e.getEffect().value().getDisplayName().getString();
		if (e.getAmplifier() > 0) {
			name += " " + Component.translatable("enchantment.level." + (e.getAmplifier() + 1)).getString();
		}
		return name;
	}

	/** Time left as m:ss (h:mm:ss past an hour), or "∞". */
	public static String time(MobEffectInstance e) {
		if (e.isInfiniteDuration()) {
			return "∞";
		}
		int s = (e.getDuration() + 19) / 20;
		if (s >= 3600) {
			return String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60);
		}
		return String.format("%d:%02d", s / 60, s % 60);
	}

	private static int timeColor(MobEffectInstance e, int tick) {
		if (e.isInfiniteDuration() || e.getDuration() > 20 * 30) {
			return 0xFFFFFFFF;
		}
		if (e.getDuration() > 20 * 10) {
			return 0xFFFFFF55;
		}
		// Last 10 seconds: red, blinking if wanted.
		return Settings.get().blink && tick / 5 % 2 == 0 ? 0xFFAA0000 : 0xFFFF5555;
	}

	static Hud.Content content(List<MobEffectInstance> effects, int tick) {
		Settings s = Settings.get();
		if (s.sort == Settings.Sort.TIME) {
			effects.sort(Comparator.comparingInt((MobEffectInstance e) -> e.isInfiniteDuration() ? Integer.MAX_VALUE : e.getDuration()));
		} else {
			effects.sort(Comparator.comparing((MobEffectInstance e) -> !e.getEffect().value().isBeneficial())
					.thenComparing(e -> e.getEffect().value().getDisplayName().getString()));
		}
		Font font = Minecraft.getInstance().font;
		int iconW = s.icons ? 11 : 0;
		int nameW = 0;
		int timeW = 0;
		for (MobEffectInstance e : effects) {
			if (s.names) {
				nameW = Math.max(nameW, font.width(name(e)));
			}
			timeW = Math.max(timeW, font.width(time(e)));
		}
		int width = PAD * 2 + iconW + (s.names ? nameW + 6 : 0) + timeW;
		int height = PAD * 2 + effects.size() * ROW - 2;
		int nameWidth = nameW;
		return new Hud.Content() {
			@Override
			public int width() {
				return width;
			}

			@Override
			public int height() {
				return height;
			}

			@Override
			public void draw(GuiGraphicsExtractor g) {
				if (s.background) {
					g.fill(0, 0, width, height, 0x90000000);
				}
				int y = PAD;
				for (MobEffectInstance e : effects) {
					int x = PAD;
					if (s.icons) {
						//? if >=1.21.6 {
						g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite(e.getEffect()), x, y, 9, 9);
						//?} elif >=1.21.2 {
						/*g.blitSprite(net.minecraft.client.renderer.RenderType::guiTextured,
								Minecraft.getInstance().getMobEffectTextures().get(e.getEffect()), x, y, 9, 9);
						*///?} else {
						/*g.blit(x, y, 0, 9, 9, Minecraft.getInstance().getMobEffectTextures().get(e.getEffect()));
						*///?}
						x += iconW;
					}
					if (s.names) {
						g.text(font, name(e), x, y + 1, e.getEffect().value().isBeneficial() ? 0xFF55FFFF : 0xFFFF7777, true);
						x += nameWidth + 6;
					}
					String t = time(e);
					// Times line up on the right.
					g.text(font, t, width - PAD - font.width(t), y + 1, timeColor(e, tick), true);
					y += ROW;
				}
			}
		};
	}

	private static Identifier sprite(Holder<MobEffect> effect) {
		return effect.unwrapKey().map(ResourceKey::identifier).map(id -> id.withPrefix("mob_effect/"))
				.orElse(Identifier.withDefaultNamespace("missingno"));
	}
}
