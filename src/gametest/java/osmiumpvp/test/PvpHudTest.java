package osmiumpvp.test;

import java.nio.file.Files;
import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import osmiumpvp.armorhud.ArmorHud;
import osmiumpvp.arrows.Arrows;
import osmiumpvp.common.ItemList;
import osmiumpvp.potions.Potions;
import osmiumpvp.common.Hud;
import osmiumpvp.potiontimer.PotionTimer;

/**
 * The HUD boxes: potion timers against the server's effect durations, the armor HUD's durability against the
 * server's item damage, the potion and arrow counters against the server's inventory, the toggle keys, and
 * moving / resizing a box with the mouse.
 */
public class PvpHudTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			osmiumpvp.potiontimer.Settings.set(new osmiumpvp.potiontimer.Settings());
			osmiumpvp.armorhud.Settings.set(new osmiumpvp.armorhud.Settings());
			osmiumpvp.potions.Settings.set(new osmiumpvp.potions.Settings());
			osmiumpvp.arrows.Settings.set(new osmiumpvp.arrows.Settings());
			osmiumpvp.totems.Settings.set(new osmiumpvp.totems.Settings());
			osmiumpvp.inventoryhud.Settings.set(new osmiumpvp.inventoryhud.Settings());
		});
		TestKeys.bind(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			context.waitTicks(40);
			server.runCommand("gamemode survival @p");
			server.runCommand("time set noon");
			server.runCommand("clear @p");
			potionTimers(context, world);
			armor(context, world);
			potionCounter(context, world);
			arrows(context, world);
			inventory(context, world);
			context.takeScreenshot("pvp-hud-all");
			toggleKeys(context);
			moveBox(context);
			editHud(context);
		}
	}

	private static ServerPlayer serverPlayer(TestSingleplayerContext world) {
		return world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0));
	}

	private static void potionTimers(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("effect give @p minecraft:strength 95 1");
		world.getServer().runCommand("effect give @p minecraft:speed 170 0");
		world.getServer().runCommand("effect give @p minecraft:slowness 7 3");
		context.waitTicks(10);
		// Server's remaining time, and the client's row for the same effect.
		String serverTime = world.getServer().computeOnServer(s -> PotionTimer.time(serverPlayer(world).getEffect(MobEffects.STRENGTH)));
		String[] client = context.computeOnClient(mc -> {
			MobEffectInstance e = mc.player.getEffect(MobEffects.STRENGTH);
			return new String[] {PotionTimer.name(e), PotionTimer.time(e)};
		});
		System.out.println("[PvpHudTest] strength row: " + client[0] + " " + client[1] + " (server " + serverTime + ")");
		if (!client[0].equals("Strength II")) {
			throw new AssertionError("FAILED: effect name is " + client[0]);
		}
		if (!client[1].equals(serverTime)) {
			throw new AssertionError("FAILED: client shows " + client[1] + ", server has " + serverTime + " left");
		}
		if (!client[1].matches("1:3\\d")) {
			throw new AssertionError("FAILED: 95s minus a moment should read 1:3x, got " + client[1]);
		}
		context.takeScreenshot("potion-timers");
		context.runOnClient(mc -> osmiumpvp.potiontimer.Settings.get().hideVanilla = true);
		context.waitTicks(2);
		context.takeScreenshot("potion-timers-vanilla-hidden");
		if (!context.computeOnClient(mc -> PotionTimer.hideVanilla())) {
			throw new AssertionError("FAILED: hide vanilla icons not on");
		}
		context.runOnClient(mc -> osmiumpvp.potiontimer.Settings.get().hideVanilla = false);
		System.out.println("[PvpHudTest] PASS: potion timers match the server");
	}

	private static void armor(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("item replace entity @p armor.head with minecraft:diamond_helmet[damage=100]");
		world.getServer().runCommand("item replace entity @p armor.chest with minecraft:netherite_chestplate");
		world.getServer().runCommand("item replace entity @p armor.feet with minecraft:iron_boots[damage=180]");
		context.waitTicks(10);
		String serverHelmet = world.getServer().computeOnServer(s -> {
			ItemStack h = serverPlayer(world).getItemBySlot(EquipmentSlot.HEAD);
			return String.valueOf(h.getMaxDamage() - h.getDamageValue());
		});
		List<String> shown = context.computeOnClient(mc -> ArmorHud.items(mc.player).stream().map(ArmorHud::durability).toList());
		String stats = context.computeOnClient(mc -> ArmorHud.stats(mc.player));
		System.out.println("[PvpHudTest] armor: " + shown + " " + stats + " (server helmet " + serverHelmet + ")");
		// Helmet, chestplate, (no leggings), boots (netherite chest 592, iron boots 195 max, 15 left).
		if (!shown.equals(List.of(serverHelmet, "592", "", "15"))) {
			throw new AssertionError("FAILED: armor durability shown as " + shown + ", server helmet " + serverHelmet);
		}
		// Diamond helmet 3 + netherite chest 8 + iron boots 2 = 13; toughness 2 + 3 = 5.
		if (!stats.equals("Armor 13  Tough 5")) {
			throw new AssertionError("FAILED: armor stats " + stats);
		}
		context.takeScreenshot("armor-hud");
		System.out.println("[PvpHudTest] PASS: armor HUD matches the server");
	}

	private static void potionCounter(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("give @p minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}] 5");
		world.getServer().runCommand("item replace entity @p container.20 with minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
		world.getServer().runCommand("item replace entity @p weapon.offhand with minecraft:potion[potion_contents={potion:\"minecraft:swiftness\"}]");
		world.getServer().runCommand("item replace entity @p container.21 with minecraft:potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
		context.waitTicks(10);
		int serverHealing = world.getServer().computeOnServer(s -> {
			int n = 0;
			for (ItemStack st : serverPlayer(world).getInventory().getNonEquipmentItems()) {
				if (BuiltInRegistries.ITEM.getKey(st.getItem()).getPath().equals("splash_potion")) {
					n += st.getCount();
				}
			}
			return n;
		});
		List<String> groups = context.computeOnClient(mc -> ItemList.count(mc.player, st -> st.is(net.minecraft.world.item.Items.POTION)
				|| st.is(net.minecraft.world.item.Items.SPLASH_POTION)).stream()
				.map(g -> g.stack().getHoverName().getString() + "=" + g.count()).toList());
		System.out.println("[PvpHudTest] potions: " + groups + " (server splash " + serverHealing + ")");
		if (!groups.contains("Splash Potion of Healing=" + serverHealing) || serverHealing != 6
				|| !groups.contains("Potion of Swiftness=1") || !groups.contains("Potion of Healing=1") || groups.size() != 3) {
			throw new AssertionError("FAILED: potion groups " + groups);
		}
		List<String> names = context.computeOnClient(mc -> ItemList.count(mc.player, st -> st.is(net.minecraft.world.item.Items.POTION)
				|| st.is(net.minecraft.world.item.Items.SPLASH_POTION)).stream().map(g -> ItemList.shortName(g.stack())).toList());
		System.out.println("[PvpHudTest] short potion names: " + names);
		if (!names.equals(List.of("Instant Health II", "Instant Health II", "Speed"))) { // splash and drinkable Healing II, Swiftness
			throw new AssertionError("FAILED: short potion names " + names);
		}
		context.runOnClient(mc -> osmiumpvp.potions.Settings.get().splash = false);
		int withoutSplash = context.computeOnClient(mc -> ItemList.count(mc.player, st -> Potions.enabled() && osmiumpvp.potions.Settings.get().splash
				&& st.is(net.minecraft.world.item.Items.SPLASH_POTION)).size());
		context.runOnClient(mc -> osmiumpvp.potions.Settings.get().splash = true);
		if (withoutSplash != 0) {
			throw new AssertionError("FAILED: splash potions still counted with Splash off");
		}
		context.takeScreenshot("potion-counter");
		System.out.println("[PvpHudTest] PASS: potion counter groups match the server");
	}

	private static void arrows(ClientGameTestContext context, TestSingleplayerContext world) {
		world.getServer().runCommand("give @p minecraft:arrow 74");
		world.getServer().runCommand("give @p minecraft:spectral_arrow 5");
		world.getServer().runCommand("give @p minecraft:tipped_arrow[potion_contents={potion:\"minecraft:slowness\"}] 3");
		world.getServer().runCommand("item replace entity @p weapon.mainhand with minecraft:bow");
		context.waitTicks(10);
		List<String> groups = context.computeOnClient(mc -> Arrows.groups(mc.player).stream()
				.map(g -> BuiltInRegistries.ITEM.getKey(g.stack().getItem()).getPath() + "=" + g.count()).toList());
		System.out.println("[PvpHudTest] arrows: " + groups);
		if (!groups.equals(List.of("arrow=74", "spectral_arrow=5", "tipped_arrow=3"))) {
			throw new AssertionError("FAILED: arrow groups " + groups);
		}
		context.runOnClient(mc -> osmiumpvp.arrows.Settings.get().split = false);
		List<String> total = context.computeOnClient(mc -> Arrows.groups(mc.player).stream().map(g -> String.valueOf(g.count())).toList());
		context.runOnClient(mc -> osmiumpvp.arrows.Settings.get().split = true);
		if (!total.equals(List.of("82"))) {
			throw new AssertionError("FAILED: arrow total " + total);
		}
		context.takeScreenshot("arrow-counter");
		System.out.println("[PvpHudTest] PASS: arrow counter matches the inventory");
	}

	/** The inventory HUD shows the server's inventory slots 9-35, in order. */
	private static void inventory(ClientGameTestContext context, TestSingleplayerContext world) {
		if (context.computeOnClient(mc -> osmiumpvp.inventoryhud.InventoryHud.enabled())) {
			throw new AssertionError("FAILED: inventory HUD should start off");
		}
		context.runOnClient(mc -> osmiumpvp.inventoryhud.InventoryHud.setEnabled(true));
		world.getServer().runCommand("item replace entity @p container.9 with minecraft:golden_apple 12");
		world.getServer().runCommand("item replace entity @p container.17 with minecraft:ender_pearl 16");
		world.getServer().runCommand("item replace entity @p container.35 with minecraft:cobweb 33");
		context.waitTicks(10);
		List<String> server = world.getServer().computeOnServer(s -> {
			var inv = serverPlayer(world).getInventory();
			List<String> out = new java.util.ArrayList<>();
			for (int i = 9; i < 36; i++) {
				out.add(inv.getItem(i).isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(inv.getItem(i).getItem()).getPath() + "x" + inv.getItem(i).getCount());
			}
			return out;
		});
		List<String> shown = context.computeOnClient(mc -> osmiumpvp.inventoryhud.InventoryHud.slots(mc.player).stream()
				.map(st -> st.isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(st.getItem()).getPath() + "x" + st.getCount()).toList());
		System.out.println("[PvpHudTest] inventory HUD: " + shown);
		if (!shown.equals(server) || !shown.get(0).equals("golden_applex12") || !shown.get(8).equals("ender_pearlx16")
				|| !shown.get(26).equals("cobwebx33")) {
			throw new AssertionError("FAILED: inventory HUD " + shown + ", server " + server);
		}
		context.takeScreenshot("inventory-hud");
		// 30% opacity: the items it draws are queued faded, other items (the hotbar) aren't.
		context.runOnClient(mc -> {
			osmiumpvp.inventoryhud.Settings.get().opacity = 0.3f;
			osmiumpvp.inventoryhud.InventoryHud.FADED.clear();
		});
		context.waitTicks(3);
		List<Float> faded = context.computeOnClient(mc -> {
			synchronized (osmiumpvp.inventoryhud.InventoryHud.FADED) {
				return List.copyOf(osmiumpvp.inventoryhud.InventoryHud.FADED.values()).stream().distinct().toList();
			}
		});
		context.takeScreenshot("inventory-hud-30-percent");
		System.out.println("[PvpHudTest] faded item opacities: " + faded);
		if (!faded.equals(List.of(0.3f))) {
			throw new AssertionError("FAILED: inventory items not faded to 30%: " + faded);
		}
		context.runOnClient(mc -> osmiumpvp.inventoryhud.Settings.get().opacity = 1f);
		System.out.println("[PvpHudTest] PASS: inventory HUD shows the server's inventory");
	}

	/** Each feature's toggle key flips it. */
	private static void toggleKeys(ClientGameTestContext context) {
		int[] keys = {InputConstants.KEY_G, InputConstants.KEY_J, InputConstants.KEY_V, InputConstants.KEY_H, InputConstants.KEY_Y, InputConstants.KEY_B};
		for (int key : keys) {
			context.getInput().pressKey(key);
		}
		context.waitTicks(3);
		List<Boolean> after = context.computeOnClient(mc -> List.of(PotionTimer.enabled(), ArmorHud.enabled(), osmiumpvp.inventoryhud.InventoryHud.enabled(),
				osmiumpvp.totems.Totems.enabled(), Potions.enabled(), Arrows.enabled()));
		if (after.contains(true)) {
			throw new AssertionError("FAILED: toggle keys left some on: " + after);
		}
		context.takeScreenshot("pvp-hud-all-off");
		for (int key : keys) {
			context.getInput().pressKey(key);
		}
		context.waitTicks(3);
		after = context.computeOnClient(mc -> List.of(PotionTimer.enabled(), ArmorHud.enabled(), osmiumpvp.inventoryhud.InventoryHud.enabled(),
				osmiumpvp.totems.Totems.enabled(), Potions.enabled(), Arrows.enabled()));
		if (after.contains(false)) {
			throw new AssertionError("FAILED: toggle keys didn't turn all back on: " + after);
		}
		System.out.println("[PvpHudTest] PASS: toggle keys");
		context.runOnClient(mc -> osmiumpvp.inventoryhud.InventoryHud.setEnabled(false)); // as it starts, for the tests after this one
	}

	/** Drag the potion timer box to the top-left with the mouse, scroll to grow it; it saves. */
	private static void moveBox(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.gui.setScreen(osmiumpvp.potiontimer.PotionTimerMenu.settings(null)));
		context.waitTicks(3);
		context.takeScreenshot("potion-timer-settings");
		context.runOnClient(mc -> {
			var s = osmiumpvp.potiontimer.Settings.get();
			mc.gui.setScreen(new Hud.MoveScreen("Potion Timers", mc.gui.screen(), s.hud,
					(sw, sh, w, h) -> new int[] {sw - w - 2, 54}, () -> new Hud.Content() {
						@Override
						public int width() {
							return 80;
						}

						@Override
						public int height() {
							return 30;
						}

						@Override
						public void draw(net.minecraft.client.gui.GuiGraphicsExtractor g) {
							g.fill(0, 0, 80, 30, 0xFF3355AA);
						}
					}, s::save));
		});
		context.waitTicks(3);
		int[] at = context.computeOnClient(mc -> new int[] {mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScale()});
		int sw = at[0];
		int scale = at[1];
		// The box starts at its default spot, top-right under the vanilla icons.
		context.getInput().setCursorPos((sw - 40) * scale, 60 * scale);
		context.waitTicks(1);
		context.getInput().holdMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(1);
		for (int i = 1; i <= 10; i++) {
			context.getInput().setCursorPos((sw - 40 - (sw - 40) * i / 10.0 + 38) * scale, (60 - 58 * i / 10.0) * scale);
			context.waitTicks(1);
		}
		context.getInput().releaseMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(2);
		context.getInput().scroll(1);
		context.waitTicks(2);
		context.takeScreenshot("potion-timer-moved");
		float[] pos = context.computeOnClient(mc -> {
			var p = osmiumpvp.potiontimer.Settings.get().hud;
			return new float[] {p.moved ? 1 : 0, p.x, p.y, p.scale};
		});
		System.out.println("[PvpHudTest] moved box: moved=" + pos[0] + " x=" + pos[1] + " y=" + pos[2] + " scale=" + pos[3]);
		if (pos[0] != 1 || pos[1] > 0.05f || pos[2] > 0.05f || Math.abs(pos[3] - 1.1f) > 0.001f) {
			throw new AssertionError("FAILED: dragging/scrolling did not move the box to the top-left at 110%");
		}
		boolean saved = context.computeOnClient(mc -> {
			try {
				return Files.readString(osmiumpvp.platform.Platform.configDir().resolve("osmiumpvp-potiontimer.json")).contains("\"scale\": 1.1");
			} catch (java.io.IOException e) {
				return false;
			}
		});
		if (!saved) {
			throw new AssertionError("FAILED: moved position was not saved");
		}
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(3);
		context.takeScreenshot("pvp-hud-moved-timer");
		context.runOnClient(mc -> mc.gui.setScreen(null));
		System.out.println("[PvpHudTest] PASS: box moves and resizes with the mouse, and saves");
	}

	/** The menu's Edit HUD button opens every box that is on; two different boxes are moved one after the other and both save. */
	private static void editHud(ClientGameTestContext context) {
		context.runOnClient(mc -> mc.gui.setScreen(new osmiumpvp.menu.MenuScreen()));
		context.waitTicks(3);
		int[] size = context.computeOnClient(mc -> new int[] {mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(),
				mc.getWindow().getGuiScale()});
		int scale = size[2];
		int[] button = context.computeOnClient(mc -> {
			for (var child : mc.gui.screen().children()) {
				if (child instanceof net.minecraft.client.gui.components.Button b && b.getMessage().getString().equals("Edit HUD")) {
					return new int[] {b.getX() + b.getWidth() / 2, b.getY() + b.getHeight() / 2};
				}
			}
			throw new AssertionError("FAILED: no Edit HUD button in the menu");
		});
		context.getInput().setCursorPos(button[0] * scale, button[1] * scale);
		context.waitTicks(1);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
		List<String> names = context.computeOnClient(mc -> mc.gui.screen() instanceof Hud.MoveScreen m ? m.names() : List.of());
		System.out.println("[PvpHudTest] Edit HUD boxes: " + names);
		if (!names.containsAll(List.of("Potion Timers", "Armor HUD", "Potion Counter", "Arrow Counter", "Totem Counter"))
				|| names.contains("Inventory HUD")) {
			throw new AssertionError("FAILED: Edit HUD should list the boxes that are on (not Inventory HUD, which is off): " + names);
		}
		context.takeScreenshot("edit-hud");
		// Armor HUD to the bottom-right corner, then grow it by scrolling over it; then Potion Timers to the bottom-left.
		context.runOnClient(mc -> {
			Hud.MoveScreen m = (Hud.MoveScreen) mc.gui.screen();
			m.select("Armor HUD");
			m.moveTo(100000, 100000);
		});
		context.getInput().setCursorPos((size[0] - 3) * scale, (size[1] - 3) * scale);
		context.waitTicks(1);
		context.getInput().scroll(1);
		context.waitTicks(1);
		context.runOnClient(mc -> {
			Hud.MoveScreen m = (Hud.MoveScreen) mc.gui.screen();
			m.select("Potion Timers");
			m.moveTo(0, 100000);
		});
		context.waitTicks(2);
		context.takeScreenshot("edit-hud-moved");
		context.runOnClient(mc -> mc.gui.screen().onClose());
		context.waitTicks(3);
		float[] got = context.computeOnClient(mc -> {
			var a = osmiumpvp.armorhud.Settings.get().hud;
			var t = osmiumpvp.potiontimer.Settings.get().hud;
			return new float[] {a.x, a.y, a.scale, t.x, t.y, t.scale};
		});
		System.out.println("[PvpHudTest] Edit HUD result: " + java.util.Arrays.toString(got));
		if (got[0] != 1 || got[1] != 1 || Math.abs(got[2] - 1.1f) > 0.001f || got[3] != 0 || got[4] != 1 || Math.abs(got[5] - 1.1f) > 0.001f) {
			throw new AssertionError("FAILED: Edit HUD did not move Armor HUD bottom-right at 110% and Potion Timers bottom-left");
		}
		boolean saved = context.computeOnClient(mc -> {
			try {
				return Files.readString(osmiumpvp.platform.Platform.configDir().resolve("osmiumpvp-armorhud.json")).contains("\"scale\": 1.1");
			} catch (java.io.IOException e) {
				return false;
			}
		});
		if (!saved) {
			throw new AssertionError("FAILED: Edit HUD did not save the Armor HUD box");
		}
		if (context.computeOnClient(mc -> mc.gui.screen() instanceof osmiumpvp.menu.MenuScreen)) {
			context.runOnClient(mc -> mc.gui.setScreen(null));
		} else {
			throw new AssertionError("FAILED: Done in Edit HUD did not go back to the menu");
		}
		context.waitTicks(2);
		context.takeScreenshot("pvp-hud-after-edit");
		System.out.println("[PvpHudTest] PASS: Edit HUD moves any box, one after another, and saves");
	}
}
