package osmiumpvp.inventoryhud;

import osmiumpvp.common.Hud;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Inventory HUD: your 27 inventory slots in three rows above the hotbar, lined up with it (or anywhere you move it). */
public class InventoryHud {
	private static final Identifier HOTBAR = Identifier.withDefaultNamespace("hud/hotbar");
	/** Same size as the vanilla hotbar: 182 wide, 22 per row, rows share their 2-pixel edge. */
	private static final int W = 182;
	private static final int ROW = 20;
	private static final int H = ROW * 3 + 2;

	/** While above 0 and below 1, items drawn get this opacity (see the mixins). */
	private static float itemAlpha = 1f;
	/** The game's item draw records made while fading, and their opacity; read when the items are put on screen. */
	public static final Map<Object, Float> FADED = Collections.synchronizedMap(new WeakHashMap<>());

	/** Called for every item drawn on screen: remembers ours if they should be see-through. */
	public static void itemQueued(Object state) {
		if (itemAlpha < 1f) {
			FADED.put(state, itemAlpha);
		}
	}

	/** The vertex color for an item draw: white, scaled down by its opacity (the item pipeline uses premultiplied alpha). */
	public static int itemColor(Object state, int color) {
		Float a = FADED.get(state);
		if (a == null) {
			return color;
		}
		int v = Math.round(a * 255);
		return v << 24 | v << 16 | v << 8 | v;
	}

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.inventoryhud.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
		});
		Hud.add("Inventory HUD", InventoryHud::enabled, () -> Settings.get().hud, InventoryHud::spot, InventoryHud::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "inventoryhud"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.player.isSpectator() || mc.gui.hud.isHidden()
					|| Hud.editing()) {
				return;
			}
			List<ItemStack> slots = slots(mc.player);
			if (Settings.get().hideEmpty && slots.stream().allMatch(ItemStack::isEmpty)) {
				return;
			}
			Hud.draw(g, Settings.get().hud, InventoryHud::spot, content(slots));
		});
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Inventory slots 9-35 (the three rows above the hotbar in the inventory screen), top row first. */
	public static List<ItemStack> slots(Player player) {
		List<ItemStack> out = new ArrayList<>();
		for (int i = 9; i < 36; i++) {
			out.add(player.getInventory().getItem(i));
		}
		return out;
	}

	/** Default spot: straight above the hotbar, above the hearts and armor bar, same left and right edges. */
	static int[] spot(int sw, int sh, int w, int h) {
		return new int[] {sw / 2 - w / 2, sh - 50 - h};
	}

	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		List<ItemStack> slots = mc.player == null ? new ArrayList<>() : slots(mc.player);
		if (slots.stream().allMatch(ItemStack::isEmpty)) {
			slots = new ArrayList<>();
			for (int i = 0; i < 27; i++) {
				slots.add(ItemStack.EMPTY);
			}
			slots.set(0, new ItemStack(Items.GOLDEN_APPLE, 12));
			slots.set(4, new ItemStack(Items.ENDER_PEARL, 16));
			slots.set(10, new ItemStack(Items.TOTEM_OF_UNDYING));
			slots.set(18, new ItemStack(Items.ARROW, 64));
		}
		return content(slots);
	}

	static Hud.Content content(List<ItemStack> slots) {
		Settings s = Settings.get();
		Minecraft mc = Minecraft.getInstance();
		return new Hud.Content() {
			@Override
			public int width() {
				return W;
			}

			@Override
			public int height() {
				return H;
			}

			@Override
			public void draw(GuiGraphicsExtractor g) {
				float a = s.opacity;
				int alpha = Math.round(a * 255) << 24;
				if (s.frame) {
					for (int row = 2; row >= 0; row--) {
						//? if >=1.21.6 {
						g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, 0, row * ROW, W, 22, a);
						//?} else {
						/*fadeOld(g, a);
						g.blitSprite(RenderPipelines.GUI_TEXTURED, HOTBAR, 0, row * ROW, W, 22);
						fadeOld(g, 1f);
						*///?}
					}
				}
				itemAlpha = a;
				//? if <1.21.6 {
				/*fadeOld(g, a);
				*///?}
				try {
					for (int i = 0; i < slots.size(); i++) {
						ItemStack stack = slots.get(i);
						if (!stack.isEmpty()) {
							g.item(stack, 3 + i % 9 * 20, 3 + i / 9 * ROW);
						}
					}
				} finally {
					itemAlpha = 1f;
					//? if <1.21.6 {
					/*fadeOld(g, 1f);
					*///?}
				}
				if (!s.counts) {
					return;
				}
				// Counts and durability bars like vanilla's, but faded the same.
				//? if <1.21.6 {
				/*// Items used to be drawn in depth; lift these above them.
				var pose = g.pose();
				pose.pushPose();
				pose.translate(0, 0, 200);
				*///?}
				for (int i = 0; i < slots.size(); i++) {
					ItemStack stack = slots.get(i);
					if (stack.isEmpty()) {
						continue;
					}
					int x = 3 + i % 9 * 20;
					int y = 3 + i / 9 * ROW;
					if (stack.isBarVisible()) {
						g.fill(x + 2, y + 13, x + 15, y + 15, alpha);
						g.fill(x + 2, y + 13, x + 2 + stack.getBarWidth(), y + 14, alpha | stack.getBarColor() & 0xFFFFFF);
					}
					if (stack.getCount() != 1) {
						String n = String.valueOf(stack.getCount());
						g.text(mc.font, n, x + 17 - mc.font.width(n), y + 9, alpha | 0xFFFFFF, true);
					}
				}
				//? if <1.21.6 {
				/*pose.popPose();
				*///?}
			}
		};
	}

	// Before 1.21.6 the GUI drew items right away, so the shader color fades them (and the frame) instead of the mixins.
	//? if <1.21.5 {
	/*private static void fadeOld(GuiGraphicsExtractor g, float a) {
		g.flush();
		com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, a);
		com.mojang.blaze3d.systems.RenderSystem.enableBlend();
	}
	*///?} elif <1.21.6 {
	/*private static void fadeOld(GuiGraphicsExtractor g, float a) {
		g.flush();
		com.mojang.blaze3d.systems.RenderSystem.setShaderColor(1f, 1f, 1f, a);
	}
	*///?}
}
