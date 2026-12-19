package osmiumpvp.totems;

import osmiumpvp.common.Hud;
import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
//? if >=1.21.11 {
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.TextGizmo;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Totem counter: counts totem pops per player (the server sends every pop to everyone nearby), shown
 * above their head and in a HUD box, plus how many totems you have left. A player's count resets
 * when they die.
 */
public class Totems {
	/** Entity events from the server: a totem saved them, and death. */
	public static final byte EVENT_TOTEM = 35;
	public static final byte EVENT_DEATH = 3;
	private static final int PAD = 2;
	private static final int MAX_LIST = 8;
	private static final float TEXT_SCALE = 0.32F;

	/** One player's pops so far. */
	public static final class Pops {
		public final UUID id;
		public String name;
		public int count;
		public long last;

		Pops(UUID id, String name) {
			this.id = id;
			this.name = name;
		}
	}

	private static final Map<UUID, Pops> POPS = new LinkedHashMap<>();
	private static ClientLevel level;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.totems.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
			// New world or server: forget the old counts.
			if (mc.level != level) {
				level = mc.level;
				POPS.clear();
			}
		});
		Hud.add("Totem Counter", Totems::enabled, () -> Settings.get().hud, Totems::spot, Totems::preview, () -> Settings.get().save());
		Platform.hud(Identifier.fromNamespaceAndPath("osmiumpvp", "totems"), (g, delta) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!enabled() || mc.player == null || mc.gui.hud.isHidden() || Hud.editing()) {
				return;
			}
			Hud.draw(g, Settings.get().hud, Totems::spot, content(ownTotems(mc.player), others(mc.player)));
		});
		Platform.onWorldFrame(delta -> drawAboveHeads(Minecraft.getInstance(), delta.getGameTimeDeltaPartialTick(false)));
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** Called for every entity event packet, on the game thread (see the mixin). */
	public static void onEntityEvent(Entity entity, byte event) {
		if (!(entity instanceof Player player)) {
			return;
		}
		if (event == EVENT_TOTEM) {
			Pops p = POPS.computeIfAbsent(player.getUUID(), id -> new Pops(id, player.getName().getString()));
			p.name = player.getName().getString();
			p.count++;
			p.last = System.currentTimeMillis();
			Minecraft mc = Minecraft.getInstance();
			if (enabled() && Settings.get().chat && player != mc.player) {
				mc.gui.hud.getChat().addClientSystemMessage(Component.literal("§6" + p.name + "§e popped a totem! §7("
						+ p.count + (p.count == 1 ? " pop)" : " pops)")));
			}
		} else if (event == EVENT_DEATH && Settings.get().resetOnDeath) {
			POPS.remove(player.getUUID());
		}
	}

	/** How many totems this player has popped since they last died (0 if none). */
	public static int pops(UUID player) {
		Pops p = POPS.get(player);
		return p == null ? 0 : p.count;
	}

	public static void clear() {
		POPS.clear();
	}

	/** Totems in your inventory, offhand included. */
	public static int ownTotems(Player player) {
		int n = 0;
		var inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			ItemStack stack = inv.getItem(i);
			if (stack.is(Items.TOTEM_OF_UNDYING)) {
				n += stack.getCount();
			}
		}
		return n;
	}

	/** Other players' pops, most recent first. */
	static List<Pops> others(Player self) {
		List<Pops> out = new ArrayList<>();
		for (Pops p : POPS.values()) {
			if (!p.id.equals(self.getUUID())) {
				out.add(p);
			}
		}
		out.sort(Comparator.comparingLong((Pops p) -> p.last).reversed());
		return out.size() > MAX_LIST ? out.subList(0, MAX_LIST) : out;
	}

	/** Default spot: left edge, a bit above the middle. */
	static int[] spot(int sw, int sh, int w, int h) {
		return new int[] {2, sh / 2 - h - 10};
	}

	static Hud.Content preview() {
		Minecraft mc = Minecraft.getInstance();
		List<Pops> sample = new ArrayList<>();
		Pops a = new Pops(UUID.randomUUID(), "Steve");
		a.count = 3;
		Pops b = new Pops(UUID.randomUUID(), "Alex");
		b.count = 1;
		sample.add(a);
		sample.add(b);
		return content(mc.player == null ? 4 : ownTotems(mc.player), sample);
	}

	private static int countColor(int n) {
		return n == 0 ? 0xFFFF5555 : n == 1 ? 0xFFFFFF55 : 0xFF55FF55;
	}

	static Hud.Content content(int own, List<Pops> others) {
		Settings s = Settings.get();
		Font font = Minecraft.getInstance().font;
		List<String> rows = new ArrayList<>();
		if (s.list) {
			for (Pops p : others) {
				rows.add(p.name + " §6" + p.count);
			}
		}
		String ownText = "x" + own;
		int width = s.own ? 18 + font.width(ownText) : 0;
		for (String r : rows) {
			width = Math.max(width, font.width(r));
		}
		int height = (s.own ? 17 : 0) + rows.size() * 10 - (rows.isEmpty() ? 0 : 1);
		int boxW = width + PAD * 2;
		int boxH = height + PAD * 2;
		return new Hud.Content() {
			@Override
			public int width() {
				return height <= 0 ? 0 : boxW;
			}

			@Override
			public int height() {
				return boxH;
			}

			@Override
			public void draw(GuiGraphicsExtractor g) {
				if (s.background) {
					g.fill(0, 0, boxW, boxH, 0x90000000);
				}
				int y = PAD;
				if (s.own) {
					g.item(new ItemStack(Items.TOTEM_OF_UNDYING), PAD, y);
					g.text(font, ownText, PAD + 18, y + 4, countColor(own), true);
					y += 17;
				}
				for (String r : rows) {
					g.text(font, r, PAD, y, 0xFFFFFFFF, true);
					y += 10;
				}
			}
		};
	}

	/** "Popped 3" over every other player who has popped, above Damage Preview / Tab Info rows. */
	private static void drawAboveHeads(Minecraft mc, float partialTick) {
		if (!enabled() || !Settings.get().aboveHead || mc.player == null || mc.level == null || POPS.isEmpty()) {
			return;
		}
		//? if >=1.21.11 {
		try (var collection = mc.levelRenderer.collectPerFrameRenderThreadGizmos()) {
		//?}
			for (Player player : mc.level.players()) {
				int count = pops(player.getUUID());
				if (count == 0 || player == mc.player || player.isInvisible()) {
					continue;
				}
				Vec3 pos = player.getPosition(partialTick);
				double distance = mc.player.getEyePosition(partialTick).distanceTo(pos);
				if (distance > 64) {
					continue;
				}
				float scale = (float) (TEXT_SCALE * Math.max(1.0, distance / 6.0));
				double rowHeight = 0.24 * scale / TEXT_SCALE;
				double y = player.getBbHeight() + (player.shouldShowName() ? 0.5 : 0.25) * scale / TEXT_SCALE;
				y += OtherOverlays.rowsAbove(player) * rowHeight;
				String text = "Popped " + count + (count == 1 ? " totem" : " totems");
				//? if >=1.21.11 {
				Gizmos.billboardText(text, pos.add(0, y, 0), TextGizmo.Style.forColorAndCentered(0xFFFFAA00).withScale(scale))
						.setAlwaysOnTop();
				//?} else {
				/*Platform.worldText(text, pos.add(0, y, 0), 0xFFFFAA00, scale);
				*///?}
			}
		//? if >=1.21.11 {
		}
		//?}
	}
}
