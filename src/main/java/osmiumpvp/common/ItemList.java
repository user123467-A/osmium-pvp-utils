package osmiumpvp.common;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

/** Counts matching items in the inventory, grouped by kind, and draws them as a list or a row of icons. */
public final class ItemList {
	private static final int PAD = 2;

	private ItemList() {
	}

	/** One kind of item and how many you have. */
	public record Group(ItemStack stack, int count) {
	}

	/** Matching items in the main inventory and offhand, grouped by item and potion type, in inventory order. */
	public static List<Group> count(Player player, Predicate<ItemStack> matches) {
		List<ItemStack> kinds = new ArrayList<>();
		List<Integer> counts = new ArrayList<>();
		List<ItemStack> stacks = new ArrayList<>(player.getInventory().getNonEquipmentItems());
		stacks.add(player.getOffhandItem());
		outer:
		for (ItemStack stack : stacks) {
			if (stack.isEmpty() || !matches.test(stack)) {
				continue;
			}
			for (int i = 0; i < kinds.size(); i++) {
				if (sameKind(kinds.get(i), stack)) {
					counts.set(i, counts.get(i) + stack.getCount());
					continue outer;
				}
			}
			kinds.add(stack.copyWithCount(1));
			counts.add(stack.getCount());
		}
		List<Group> out = new ArrayList<>();
		for (int i = 0; i < kinds.size(); i++) {
			out.add(new Group(kinds.get(i), counts.get(i)));
		}
		return out;
	}

	public static boolean sameKind(ItemStack a, ItemStack b) {
		return a.getItem() == b.getItem()
				&& java.util.Objects.equals(a.get(DataComponents.POTION_CONTENTS), b.get(DataComponents.POTION_CONTENTS));
	}

	/**
	 * Icons with counts, either one per line with names (list) or side by side (row).
	 * {@code marked} (may be null) gets a highlight, e.g. the arrow your bow fires next.
	 */
	public static Hud.Content content(List<Group> groups, boolean list, boolean names, boolean background, ItemStack marked) {
		Font font = Minecraft.getInstance().font;
		int width;
		int height;
		if (list) {
			int textW = 0;
			for (Group g : groups) {
				textW = Math.max(textW, font.width(text(g, names)));
			}
			width = 18 + textW;
			height = groups.size() * 17 - 1;
		} else {
			width = groups.size() * 18 - 2;
			height = 16;
		}
		int boxW = width + PAD * 2;
		int boxH = height + PAD * 2;
		return new Hud.Content() {
			@Override
			public int width() {
				return groups.isEmpty() ? 0 : boxW;
			}

			@Override
			public int height() {
				return boxH;
			}

			@Override
			public void draw(GuiGraphicsExtractor g) {
				if (background) {
					g.fill(0, 0, boxW, boxH, 0x90000000);
				}
				int x = PAD;
				int y = PAD;
				for (Group group : groups) {
					boolean mark = marked != null && sameKind(marked, group.stack());
					if (mark) {
						g.fill(x - 1, y - 1, x + 17, y + 17, 0x80FFFFFF);
					}
					g.item(group.stack(), x, y);
					if (list) {
						g.text(font, text(group, names), x + 18, y + 4, mark ? 0xFFFFFF55 : 0xFFFFFFFF, true);
						y += 17;
					} else {
						g.itemDecorations(font, group.stack(), x, y, String.valueOf(group.count()));
						x += 18;
					}
				}
			}
		};
	}

	private static String text(Group g, boolean names) {
		return names ? g.count() + "  " + shortName(g.stack()) : String.valueOf(g.count());
	}

	/**
	 * Just what the potion does, e.g. "Instant Health II" instead of "Splash Potion of Healing" (the icon already
	 * shows splash / lingering / arrow). Items without effects keep their name, minus any "... of ".
	 */
	public static String shortName(ItemStack stack) {
		PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
		if (contents != null) {
			List<String> effects = new ArrayList<>();
			for (MobEffectInstance e : contents.getAllEffects()) {
				String name = e.getEffect().value().getDisplayName().getString();
				if (e.getAmplifier() > 0) {
					name += " " + Component.translatable("enchantment.level." + (e.getAmplifier() + 1)).getString();
				}
				effects.add(name);
			}
			if (!effects.isEmpty()) {
				return String.join(", ", effects);
			}
		}
		String name = stack.getHoverName().getString();
		int of = name.indexOf(" of ");
		return of >= 0 && contents != null ? name.substring(of + 4) : name;
	}
}
