package osmiumpvp.test;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import osmiumpvp.blockhighlight.BlockHighlight;
import osmiumpvp.blockhighlight.PickScreen;
import osmiumpvp.fpsping.FpsPing;
import osmiumpvp.helddurability.HeldDurability;
import osmiumpvp.hitboxes.Hitboxes;

/**
 * Held Durability against the server's items; Hitboxes red exactly when an attack would land (near, far, behind a
 * wall); Block Highlight picked with the mouse, only on uncovered blocks; FPS & Ping; and all four toggle keys.
 */
public class PvpToolsTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			osmiumpvp.helddurability.Settings.set(new osmiumpvp.helddurability.Settings());
			osmiumpvp.hitboxes.Settings.set(new osmiumpvp.hitboxes.Settings());
			osmiumpvp.blockhighlight.Settings.set(new osmiumpvp.blockhighlight.Settings());
			osmiumpvp.fpsping.Settings.set(new osmiumpvp.fpsping.Settings());
			BlockHighlight.blocksChanged();
		});
		TestKeys.bind(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			run(world, "gamemode survival @p");
			run(world, "time set noon");
			run(world, "gamerule minecraft:spawn_mobs false");
			run(world, "kill @e[type=!player]");
			run(world, "fill -12 100 -12 12 100 12 minecraft:stone");
			run(world, "tp @p 0.5 101 0.5 0 10");
			context.waitTicks(20);
			durability(context, world);
			hitboxes(context, world);
			blocks(context, world);
			fpsPing(context, world);
			keys(context);
		}
	}

	private static void run(TestSingleplayerContext world, String command) {
		world.getServer().runCommand(command);
	}

	private static void durability(ClientGameTestContext context, TestSingleplayerContext world) {
		run(world, "item replace entity @p weapon.mainhand with minecraft:netherite_sword[damage=531]");
		run(world, "item replace entity @p weapon.offhand with minecraft:shield[damage=300]");
		context.waitTicks(10);
		List<String> server = world.getServer().computeOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			return List.of(left(p.getMainHandItem()), left(p.getOffhandItem()));
		});
		List<String> shown = shownDurability(context);
		System.out.println("[PvpToolsTest] held durability " + shown + " (server " + server + ")");
		if (!shown.equals(server) || !shown.equals(List.of("1500", "36"))) {
			throw new AssertionError("FAILED: held durability " + shown + ", server " + server);
		}
		context.takeScreenshot("held-durability");
		run(world, "item replace entity @p weapon.offhand with minecraft:totem_of_undying");
		context.waitTicks(10);
		if (!shownDurability(context).equals(List.of("1500"))) {
			throw new AssertionError("FAILED: a totem has no durability, but shows " + shownDurability(context));
		}
		System.out.println("[PvpToolsTest] PASS: held durability matches the server");
	}

	private static List<String> shownDurability(ClientGameTestContext context) {
		return context.computeOnClient(mc -> HeldDurability.items(mc.player).stream().map(HeldDurability::durability).toList());
	}

	private static String left(ItemStack stack) {
		return String.valueOf(stack.getMaxDamage() - stack.getDamageValue());
	}

	private static Entity husk(Minecraft mc) {
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e.getType() == EntityTypes.HUSK) {
				return e;
			}
		}
		throw new AssertionError("FAILED: no husk on the client");
	}

	private static void hitboxes(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(mc -> Hitboxes.setEnabled(true));
		run(world, "summon minecraft:husk 0.5 101 3 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
		run(world, "summon minecraft:end_crystal -2.5 101 5.5 {ShowBottom:0b}");
		context.waitTicks(20);
		expectHit(context, true, "2.5 blocks away");
		context.takeScreenshot("hitbox-in-reach");
		// What's red really takes the hit.
		float before = huskHealth(world);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(10);
		if (huskHealth(world) >= before) {
			throw new AssertionError("FAILED: the box was red but the attack did no damage");
		}
		run(world, "tp @e[type=husk] 0.5 101 6");
		context.waitTicks(20);
		expectHit(context, false, "5.5 blocks away");
		context.takeScreenshot("hitbox-out-of-reach");
		// Behind a wall: near enough, but blocked. The wall hides the box too.
		run(world, "tp @e[type=husk] 0.5 101 3.5");
		run(world, "fill -1 101 2 1 102 2 minecraft:stone");
		context.waitTicks(20);
		expectHit(context, false, "behind a wall");
		context.takeScreenshot("hitbox-behind-wall");
		run(world, "fill -1 101 2 1 103 2 minecraft:air");
		run(world, "effect give @e[type=husk] minecraft:invisibility 100");
		context.waitTicks(10);
		if (context.computeOnClient(mc -> Hitboxes.shows(mc, husk(mc)))) {
			throw new AssertionError("FAILED: an invisible mob has a hitbox");
		}
		run(world, "effect clear @e[type=husk]");
		run(world, "tp @e[type=husk] 0.5 101 3");
		colors(context);
		run(world, "kill @e[type=!player]");
		context.waitTicks(30);
		System.out.println("[PvpToolsTest] PASS: hitboxes are red only when the attack lands");
	}

	/** Green for "can hit" from the rainbow bar and the square, purple for normal as a hex code; both saved. */
	private static void colors(ClientGameTestContext context) {
		var s = context.computeOnClient(mc -> osmiumpvp.hitboxes.Settings.get());
		context.runOnClient(mc -> mc.gui.setScreen(new osmiumpvp.hitboxes.ColorScreen("Hitbox colors", null, List.of(
				new osmiumpvp.hitboxes.ColorScreen.Entry("Can hit", () -> s.hitColor, c -> s.hitColor = c, Hitboxes.RED)), s::save)));
		context.waitTicks(3);
		click(context, context.computeOnClient(mc -> ((osmiumpvp.hitboxes.ColorScreen) mc.gui.screen()).bar(1 / 3f)));
		click(context, context.computeOnClient(mc -> ((osmiumpvp.hitboxes.ColorScreen) mc.gui.screen()).square(1, 1)));
		context.takeScreenshot("hitbox-colors");
		context.runOnClient(mc -> mc.gui.setScreen(new osmiumpvp.hitboxes.ColorScreen("Hitbox colors", null, List.of(
				new osmiumpvp.hitboxes.ColorScreen.Entry("Normal", () -> s.color, c -> s.color = c, Hitboxes.WHITE)), s::save)));
		context.waitTicks(3);
		typeHex(context, "#AA00FF");
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(5);
		context.takeScreenshot("hitbox-own-colors");
		System.out.println("[PvpToolsTest] hitbox colors " + Integer.toHexString(s.color) + " / " + Integer.toHexString(s.hitColor));
		if (s.color != 0xFFAA00FF || (s.hitColor >> 8 & 255) != 255 || (s.hitColor >> 16 & 255) > 8 || (s.hitColor & 255) > 8) {
			throw new AssertionError("FAILED: picked colors not used");
		}
		try {
			if (!java.nio.file.Files.readString(osmiumpvp.platform.Platform.configDir().resolve("osmiumpvp-hitboxes.json")).contains("\"color\": " + s.color)) {
				throw new AssertionError("FAILED: picked color not saved");
			}
		} catch (java.io.IOException e) {
			throw new AssertionError(e);
		}
	}

	private static void typeHex(ClientGameTestContext context, String hex) {
		click(context, context.computeOnClient(mc -> mc.gui.screen() instanceof osmiumpvp.hitboxes.ColorScreen c ? c.hexBox()
				: ((osmiumpvp.fpsping.ColorScreen) mc.gui.screen()).hexBox()));
		for (int i = 0; i < 7; i++) {
			context.getInput().pressKey(InputConstants.KEY_BACKSPACE);
			context.getInput().pressKey(InputConstants.KEY_DELETE);
		}
		context.getInput().typeChars(hex);
		context.waitTicks(2);
	}

	private static float huskHealth(TestSingleplayerContext world) {
		return world.getServer().computeOnServer(s -> s.overworld().getEntities(EntityTypes.HUSK, e -> true).get(0).getHealth());
	}

	private static void expectHit(ClientGameTestContext context, boolean want, String where) {
		boolean[] got = context.computeOnClient(mc -> new boolean[] {Hitboxes.shows(mc, husk(mc)), Hitboxes.canHit(mc, husk(mc))});
		if (!got[0] || got[1] != want) {
			throw new AssertionError("FAILED: husk " + where + ": box " + got[0] + ", red " + got[1]);
		}
	}

	private static void blocks(ClientGameTestContext context, TestSingleplayerContext world) {
		run(world, "setblock -2 101 5 minecraft:obsidian");
		run(world, "setblock 2 101 5 minecraft:obsidian");
		run(world, "setblock 2 102 5 minecraft:chest");
		// One block fully buried in stone, one behind a wall but open on its other sides.
		run(world, "fill 5 101 4 7 103 6 minecraft:stone");
		run(world, "setblock 6 102 5 minecraft:obsidian");
		run(world, "fill -7 101 4 -5 103 4 minecraft:stone");
		run(world, "setblock -6 101 6 minecraft:obsidian");
		context.waitTicks(10);
		if (!marks(context).isEmpty()) {
			throw new AssertionError("FAILED: blocks highlighted before any were picked");
		}
		// Pick obsidian in the default color and chests in another, with the mouse.
		context.runOnClient(mc -> mc.gui.setScreen(new PickScreen(null)));
		context.waitTicks(3);
		context.takeScreenshot("pick-blocks");
		context.getInput().typeChars("obsidian");
		context.waitTicks(3);
		click(context, context.computeOnClient(mc -> ((PickScreen) mc.gui.screen()).cell(Blocks.OBSIDIAN)));
		context.takeScreenshot("pick-blocks-search");
		click(context, context.computeOnClient(mc -> ((PickScreen) mc.gui.screen()).swatch(8)));
		context.runOnClient(mc -> mc.gui.setScreen(new PickScreen(null)));
		context.waitTicks(2);
		click(context, context.computeOnClient(mc -> ((PickScreen) mc.gui.screen()).swatch(8)));
		context.getInput().typeChars("chest");
		context.waitTicks(3);
		click(context, context.computeOnClient(mc -> ((PickScreen) mc.gui.screen()).cell(Blocks.CHEST)));
		context.getInput().pressKey(InputConstants.KEY_ESCAPE);
		context.waitTicks(10);
		var picked = context.computeOnClient(mc -> osmiumpvp.blockhighlight.Settings.get().blocks);
		System.out.println("[PvpToolsTest] picked " + picked);
		if (!picked.equals(java.util.Map.of("minecraft:obsidian", PickScreen.COLORS[5], "minecraft:chest", PickScreen.COLORS[8]))) {
			throw new AssertionError("FAILED: picked " + picked);
		}
		context.takeScreenshot("block-highlight");
		List<BlockPos> marks = marks(context);
		System.out.println("[PvpToolsTest] highlighted " + marks);
		if (marks.size() != 4 || marks.contains(new BlockPos(6, 102, 5)) || !marks.contains(new BlockPos(-2, 101, 5))) {
			throw new AssertionError("FAILED: highlighted " + marks + ", wanted the three uncovered obsidian and the chest, not the buried one");
		}
		run(world, "setblock -2 101 5 minecraft:air");
		run(world, "setblock 0 101 4 minecraft:obsidian");
		context.waitTicks(10);
		marks = marks(context);
		if (marks.contains(new BlockPos(-2, 101, 5)) || !marks.contains(new BlockPos(0, 101, 4))) {
			throw new AssertionError("FAILED: highlight didn't follow a broken and a placed block: " + marks);
		}
		// Infinite range: a block 60 blocks away, one just as far behind a wall (found, but the wall hides it), none past 32 otherwise.
		run(world, "fill -3 101 60 3 101 60 minecraft:obsidian");
		run(world, "fill 6 100 56 14 108 56 minecraft:stone");
		run(world, "fill 8 101 58 12 103 58 minecraft:obsidian");
		run(world, "fill -3 101 4 3 103 5 minecraft:air");
		context.runOnClient(mc -> osmiumpvp.blockhighlight.Settings.get().range = 32);
		context.waitTicks(20);
		BlockPos farAway = new BlockPos(0, 101, 60);
		if (marks(context).contains(farAway)) {
			throw new AssertionError("FAILED: range 32 highlights a block 60 away");
		}
		context.runOnClient(mc -> osmiumpvp.blockhighlight.Settings.get().range = osmiumpvp.blockhighlight.Settings.INFINITE);
		int waited = 0;
		while (!marks(context).contains(farAway) && waited++ < 100) {
			context.waitTicks(1);
		}
		System.out.println("[PvpToolsTest] infinite range found the far block after " + waited + " ticks");
		if (waited >= 100) {
			throw new AssertionError("FAILED: infinite range doesn't highlight a block 60 away");
		}
		context.takeScreenshot("block-highlight-infinite");
		// The worst case, highlighting the ground itself, stays within the limit.
		context.runOnClient(mc -> {
			osmiumpvp.blockhighlight.Settings.get().blocks.put("minecraft:stone", 0xFFFFFF00);
			BlockHighlight.blocksChanged();
		});
		context.waitTicks(40);
		int many = marks(context).size();
		System.out.println("[PvpToolsTest] with stone: " + many + " blocks");
		context.runOnClient(mc -> {
			osmiumpvp.blockhighlight.Settings.get().blocks.remove("minecraft:stone");
			BlockHighlight.blocksChanged();
		});
		if (many > 1500) {
			throw new AssertionError("FAILED: " + many + " blocks highlighted at once");
		}
		System.out.println("[PvpToolsTest] PASS: block highlight");
	}

	private static List<BlockPos> marks(ClientGameTestContext context) {
		return context.computeOnClient(mc -> BlockHighlight.marks().stream().map(BlockHighlight.Mark::pos).toList());
	}

	private static void click(ClientGameTestContext context, int[] at) {
		if (at == null) {
			throw new AssertionError("FAILED: nothing to click");
		}
		int scale = context.computeOnClient(mc -> mc.getWindow().getGuiScale());
		context.getInput().setCursorPos(at[0] * scale, at[1] * scale);
		context.waitTicks(1);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTicks(3);
	}

	private static void fpsPing(ClientGameTestContext context, TestSingleplayerContext world) {
		context.runOnClient(mc -> FpsPing.setEnabled(true));
		context.waitTicks(3);
		int server = world.getServer().computeOnServer(s -> s.getPlayerList().getPlayers().get(0).connection.latency());
		List<String> texts = context.computeOnClient(FpsPing::texts);
		System.out.println("[PvpToolsTest] " + texts + " (server ping " + server + ")");
		if (texts.size() != 2 || !texts.get(0).matches("\\d+ FPS") || !texts.get(1).matches("\\d+ ms")) {
			throw new AssertionError("FAILED: FPS & Ping shows " + texts);
		}
		context.runOnClient(mc -> mc.gui.setScreen(osmiumpvp.fpsping.FpsPingMenu.settings(null)));
		context.waitTicks(2);
		context.clickScreenButton("Text colors...");
		context.waitTicks(3);
		typeHex(context, "55FF55");
		context.clickScreenButton("Ping");
		context.waitTicks(3);
		typeHex(context, "#FF55FF");
		context.takeScreenshot("fps-ping-colors");
		context.runOnClient(mc -> mc.gui.setScreen(null));
		context.waitTicks(3);
		context.takeScreenshot("fps-ping");
		var s = context.computeOnClient(mc -> osmiumpvp.fpsping.Settings.get());
		if (s.fpsColor != 0xFF55FF55 || s.pingColor != 0xFFFF55FF) {
			throw new AssertionError("FAILED: FPS / ping colors " + Integer.toHexString(s.fpsColor) + " " + Integer.toHexString(s.pingColor));
		}
		System.out.println("[PvpToolsTest] PASS: FPS & Ping");
	}

	private static void keys(ClientGameTestContext context) {
		int[] keys = {InputConstants.KEY_Z, InputConstants.KEY_X, InputConstants.KEY_C, InputConstants.KEY_COMMA};
		for (boolean want : new boolean[] {false, true}) {
			for (int key : keys) {
				context.getInput().pressKey(key);
			}
			context.waitTicks(3);
			List<Boolean> on = context.computeOnClient(mc -> List.of(HeldDurability.enabled(), Hitboxes.enabled(), BlockHighlight.enabled(), FpsPing.enabled()));
			if (on.contains(!want)) {
				throw new AssertionError("FAILED: toggle keys: " + on);
			}
		}
		// Back to how a new player has them, for MenuTest.
		context.runOnClient(mc -> {
			Hitboxes.setEnabled(false);
			FpsPing.setEnabled(false);
		});
		System.out.println("[PvpToolsTest] PASS: toggle keys");
	}
}
