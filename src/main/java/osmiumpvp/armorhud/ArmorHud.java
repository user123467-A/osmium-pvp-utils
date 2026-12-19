package osmiumpvp.armorhud;

import osmiumpvp.common.Hud;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Armor HUD: your armor (and optionally held items) with durability, next to the hotbar or anywhere you move it. */
public class ArmorHud {
	private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
	private static final int PAD = 2;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.armorhud.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Hud.add("Armor HUD", ArmorHud::enabled, () -> Settings.get().hud, ArmorHud::spot, ArmorHud::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "armorhud"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()
					|| Hud.editing()) {
				return;
			}
			Hud.draw(g, Settings.get().hud, ArmorHud::spot, content(items(mc.player), stats(mc.player)));
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Default spot: beside the hotbar, on the side away from the offhand slot (past the attack indicator if it's there). */
	static int[] spot(int sw, int sh, int w, int h) {
		Minecraft mc = Minecraft.getInstance();
		boolean rightSide = mc.player == null || mc.player.getMainArm() == HumanoidArm.RIGHT;
		int gap = 6 + (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR ? 24 : 0);
		int x = rightSide ? sw / 2 + 91 + gap : sw / 2 - 91 - gap - w;
		return new int[] {x, sh - h - 1};
	}

	/** Armor top to bottom, then main hand and offhand if wanted. Empty slots stay as gaps unless hidden. */
	public static List<ItemStack> items(Player player) {
		Settings s = Settings.get();
		List<ItemStack> out = new ArrayList<>();
		for (EquipmentSlot slot : ARMOR) {
			out.add(player.getItemBySlot(slot));
		}
		if (s.held) {
			out.add(player.getMainHandItem());
			out.add(player.getOffhandItem());
		}
		if (s.hideEmpty) {
			out.removeIf(ItemStack::isEmpty);
		}
		return out;
	}

	/** "Armor 20  Tough 12" from your attributes. */
	public static String stats(Player player) {
		return "Armor " + num(player.getAttributeValue(Attributes.ARMOR)) + "  Tough " + num(player.getAttributeValue(Attributes.ARMOR_TOUGHNESS));
	}

	private static String num(double v) {
		return v == Math.floor(v) ? String.valueOf((int) v) : String.format(Locale.ROOT, "%.1f", v);
	}

	/** The durability text for this item, or "" if it has none (or text is off). */
	public static String durability(ItemStack stack) {
		if (stack.isEmpty() || !stack.isDamageableItem()) {
			return "";
		}
		int max = stack.getMaxDamage();
		int left = max - stack.getDamageValue();
		return switch (Settings.get().text) {
			case PERCENT -> Math.round(left * 100f / max) + "%";
			case LEFT -> String.valueOf(left);
			case LEFT_MAX -> left + "/" + max;
			case NONE -> "";
		};
	}

	private static int color(ItemStack stack) {
		float f = (stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage();
		return f > 0.5f ? 0xFF55FF55 : f > 0.25f ? 0xFFFFFF55 : f > 0.1f ? 0xFFFFAA00 : 0xFFFF5555;
	}

	/** Example armor for the move screen when you aren't wearing any. */
	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null && wearsArmor(mc.player)) {
			return content(items(mc.player), stats(mc.player));
		}
		List<ItemStack> sample = new ArrayList<>();
		int[] damage = {40, 300, 120, 400};
		ItemStack[] set = {new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE),
				new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS)};
		for (int i = 0; i < set.length; i++) {
			set[i].setDamageValue(damage[i]);
			sample.add(set[i]);
		}
		if (Settings.get().held) {
			sample.add(new ItemStack(Items.NETHERITE_SWORD));
			sample.add(new ItemStack(Items.TOTEM_OF_UNDYING));
		}
		return content(sample, "Armor 20  Tough 12");
	}

	private static boolean wearsArmor(Player player) {
		for (EquipmentSlot slot : ARMOR) {
			if (!player.getItemBySlot(slot).isEmpty()) {
				return true;
			}
		}
		return false;
	}

	static Hud.Content content(List<ItemStack> items, String stats) {
		Settings s = Settings.get();
		Font font = Minecraft.getInstance().font;
		boolean row = s.layout == Settings.Layout.ROW;
		boolean anyText = s.text != Settings.Text.NONE;
		int statsH = s.stats ? 10 : 0;
		int statsW = s.stats ? font.width(stats) : 0;

		// Each cell: the item (16x16) and its durability text, under it (row) or beside it (column).
		int[] cellW = new int[items.size()];
		int textW = 0;
		for (int i = 0; i < items.size(); i++) {
			int w = font.width(durability(items.get(i)));
			textW = Math.max(textW, w);
			cellW[i] = row ? Math.max(16, w) + 4 : 16;
		}
		int itemsW;
		int itemsH;
		if (row) {
			int sum = 0;
			for (int w : cellW) {
				sum += w;
			}
			itemsW = Math.max(0, sum - 4);
			itemsH = 16 + (anyText ? 9 : 0);
		} else {
			itemsW = 16 + (anyText && textW > 0 ? 2 + textW : 0);
			itemsH = items.size() * 17 - 1;
		}
		int width = Math.max(itemsW, statsW) + PAD * 2;
		int height = statsH + itemsH + PAD * 2;
		return new Hud.Content() {
			@Override
			public int width() {
				return items.isEmpty() && !s.stats ? 0 : width;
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
				if (s.stats) {
					g.text(font, stats, PAD, PAD, 0xFFFFFFFF, true);
				}
				int x = PAD;
				int y = PAD + statsH;
				for (int i = 0; i < items.size(); i++) {
					ItemStack stack = items.get(i);
					String text = durability(stack);
					if (row) {
						int ix = x + (cellW[i] - 4 - 16) / 2;
						g.item(stack, ix, y);
						g.itemDecorations(font, stack, ix, y);
						if (!text.isEmpty()) {
							g.text(font, text, x + (cellW[i] - 4 - font.width(text)) / 2, y + 17, color(stack), true);
						}
						x += cellW[i];
					} else {
						g.item(stack, x, y);
						g.itemDecorations(font, stack, x, y);
						if (!text.isEmpty()) {
							g.text(font, text, x + 18, y + 4, color(stack), true);
						}
						y += 17;
					}
				}
			}
		};
	}
}
