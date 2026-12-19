package osmiumpvp.helddurability;

import osmiumpvp.common.Hud;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.ArrayList;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Held Durability: how much durability the items in your main hand and offhand have left, as numbers. */
public class HeldDurability {
	private static final int PAD = 2;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.helddurability.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Hud.add("Held Durability", HeldDurability::enabled, () -> Settings.get().hud, HeldDurability::spot, HeldDurability::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "helddurability"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()
					|| Hud.editing()) {
				return;
			}
			Hud.draw(g, Settings.get().hud, HeldDurability::spot, content(items(mc.player)));
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Default spot: beside the hotbar, just past the offhand slot (the Armor HUD is on the other side). */
	static int[] spot(int sw, int sh, int w, int h) {
		Minecraft mc = Minecraft.getInstance();
		boolean offhandLeft = mc.player == null || mc.player.getMainArm() == HumanoidArm.RIGHT;
		int gap = 29 + 4;
		return new int[] {offhandLeft ? sw / 2 - 91 - gap - w : sw / 2 + 91 + gap, sh - h - 1};
	}

	/** The held items that have durability: main hand first, then offhand. */
	public static List<ItemStack> items(Player player) {
		Settings s = Settings.get();
		List<ItemStack> out = new ArrayList<>();
		if (s.mainHand) {
			out.add(player.getMainHandItem());
		}
		if (s.offhand) {
			out.add(player.getOffhandItem());
		}
		out.removeIf(stack -> stack.isEmpty() || !stack.isDamageableItem());
		return out;
	}

	public static String durability(ItemStack stack) {
		int max = stack.getMaxDamage();
		int left = max - stack.getDamageValue();
		return switch (Settings.get().text) {
			case LEFT -> String.valueOf(left);
			case LEFT_MAX -> left + "/" + max;
			case PERCENT -> Math.round(left * 100f / max) + "%";
		};
	}

	private static int color(ItemStack stack) {
		float f = (stack.getMaxDamage() - stack.getDamageValue()) / (float) stack.getMaxDamage();
		return f > 0.5f ? 0xFF55FF55 : f > 0.25f ? 0xFFFFFF55 : f > 0.1f ? 0xFFFFAA00 : 0xFFFF5555;
	}

	/** Example items for the move screen when you aren't holding any. */
	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		List<ItemStack> held = mc.player == null ? List.of() : items(mc.player);
		if (held.isEmpty()) {
			ItemStack sword = new ItemStack(Items.NETHERITE_SWORD);
			sword.setDamageValue(431);
			ItemStack shield = new ItemStack(Items.SHIELD);
			shield.setDamageValue(200);
			held = List.of(sword, shield);
		}
		return content(held);
	}

	static Hud.Content content(List<ItemStack> items) {
		Settings s = Settings.get();
		Font font = Minecraft.getInstance().font;
		boolean row = s.layout == Settings.Layout.ROW;
		int icon = s.icons ? 18 : 0;
		int cellH = s.icons ? 16 : 9;
		int sum = 0;
		int widest = 0;
		for (ItemStack stack : items) {
			int w = icon + font.width(durability(stack));
			sum += w + 6;
			widest = Math.max(widest, w);
		}
		int width = items.isEmpty() ? 0 : (row ? sum - 6 : widest) + PAD * 2;
		int height = (row ? cellH : items.size() * (cellH + 1) - 1) + PAD * 2;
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
				int x = PAD;
				int y = PAD;
				for (ItemStack stack : items) {
					String text = durability(stack);
					if (s.icons) {
						g.item(stack, x, y);
					}
					g.text(font, text, x + icon, y + (cellH - 8) / 2, color(stack), true);
					if (row) {
						x += icon + font.width(text) + 6;
					} else {
						y += cellH + 1;
					}
				}
			}
		};
	}
}
