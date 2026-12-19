package osmiumpvp.arrows;

import osmiumpvp.common.Hud;
import osmiumpvp.common.ItemList;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.alchemy.PotionContents;

/** Arrow counter: how many arrows you carry (per kind, or one total), by default only while holding a bow or crossbow. */
public class Arrows {
	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.arrows.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Hud.add("Arrow Counter", Arrows::enabled, () -> Settings.get().hud, Arrows::spot, Arrows::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "arrows"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()
					|| Hud.editing()) {
				return;
			}
			ItemStack bow = bow(mc.player);
			if (Settings.get().onlyWithBow && bow.isEmpty()) {
				return;
			}
			List<ItemList.Group> groups = groups(mc.player);
			if (groups.isEmpty() && !bow.isEmpty()) {
				groups = List.of(new ItemList.Group(new ItemStack(Items.ARROW), 0)); // holding a bow with no arrows: show 0
			}
			Hud.draw(g, Settings.get().hud, Arrows::spot, content(groups, bow.isEmpty() ? null : mc.player.getProjectile(bow)));
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** The bow or crossbow in your main hand or offhand, or empty. */
	static ItemStack bow(Player player) {
		if (player.getMainHandItem().getItem() instanceof ProjectileWeaponItem) {
			return player.getMainHandItem();
		}
		if (player.getOffhandItem().getItem() instanceof ProjectileWeaponItem) {
			return player.getOffhandItem();
		}
		return ItemStack.EMPTY;
	}

	/** Arrows by kind, or one plain-arrow group with the total when not split. */
	public static List<ItemList.Group> groups(Player player) {
		List<ItemList.Group> groups = ItemList.count(player, stack -> stack.is(ItemTags.ARROWS));
		if (Settings.get().split || groups.isEmpty()) {
			return groups;
		}
		int total = 0;
		for (ItemList.Group g : groups) {
			total += g.count();
		}
		return List.of(new ItemList.Group(new ItemStack(Items.ARROW), total));
	}

	/** Default spot: just right of the crosshair. */
	static int[] spot(int sw, int sh, int w, int h) {
		return new int[] {sw / 2 + 10, sh / 2 + 6};
	}

	static Hud.Content content(List<ItemList.Group> groups, ItemStack next) {
		Settings s = Settings.get();
		// Only worth marking the next arrow when there is more than one kind.
		return ItemList.content(groups, s.list, s.names, s.background, s.split && groups.size() > 1 ? next : null);
	}

	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		List<ItemList.Group> groups = mc.player == null ? List.of() : groups(mc.player);
		if (groups.isEmpty()) {
			groups = Settings.get().split
					? List.of(new ItemList.Group(new ItemStack(Items.ARROW), 64), new ItemList.Group(new ItemStack(Items.SPECTRAL_ARROW), 12),
							new ItemList.Group(PotionContents.createItemStack(Items.TIPPED_ARROW, net.minecraft.world.item.alchemy.Potions.SLOWNESS), 8))
					: List.of(new ItemList.Group(new ItemStack(Items.ARROW), 84));
		}
		return content(groups, groups.get(0).stack());
	}
}
