package osmiumpvp.potions;

import osmiumpvp.common.Hud;
import osmiumpvp.common.ItemList;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;

/** Potion counter: how many of each potion you carry (drinkable, splash, lingering), grouped by type. */
public class Potions {
	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.potions.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Hud.add("Potion Counter", Potions::enabled, () -> Settings.get().hud, Potions::spot, Potions::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "potions"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()
					|| Hud.editing()) {
				return;
			}
			Hud.draw(g, Settings.get().hud, Potions::spot, content(ItemList.count(mc.player, Potions::counts)));
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Whether this item is a potion of a kind being counted. */
	static boolean counts(ItemStack stack) {
		Settings s = Settings.get();
		return s.drink && stack.is(Items.POTION) || s.splash && stack.is(Items.SPLASH_POTION) || s.lingering && stack.is(Items.LINGERING_POTION);
	}

	/** Default spot: left edge, a bit below the middle. */
	static int[] spot(int sw, int sh, int w, int h) {
		return new int[] {2, sh / 2 + 10};
	}

	static Hud.Content content(List<ItemList.Group> groups) {
		Settings s = Settings.get();
		return ItemList.content(groups, s.list, s.names, s.background, null);
	}

	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		List<ItemList.Group> groups = mc.player == null ? List.of() : ItemList.count(mc.player, Potions::counts);
		if (groups.isEmpty()) {
			groups = List.of(new ItemList.Group(potion(Items.SPLASH_POTION, net.minecraft.world.item.alchemy.Potions.STRONG_HEALING), 24),
					new ItemList.Group(potion(Items.POTION, net.minecraft.world.item.alchemy.Potions.STRONG_SWIFTNESS), 3),
					new ItemList.Group(potion(Items.POTION, net.minecraft.world.item.alchemy.Potions.LONG_FIRE_RESISTANCE), 1));
		}
		return content(groups);
	}

	private static ItemStack potion(Item item, Holder<Potion> potion) {
		return PotionContents.createItemStack(item, potion);
	}
}
