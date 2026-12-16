package osmiumpvp.test;

import java.util.List;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.loader.api.FabricLoader;
import osmiumpvp.menu.CommandsScreen;
import osmiumpvp.menu.MenuScreen;

/**
 * With Osmium Utils Extras but no Osmium Utils, this mod's menu is the only one, so it shows the Extras' buttons and
 * commands. Run it with the Extras jar: {@code -PextraMods=<osmium-utils-extras jar>}. Without it, this test skips.
 */
public class ExtrasMergeTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!FabricLoader.getInstance().isModLoaded("osmiumutils-extras")) {
			System.out.println("[ExtrasMergeTest] SKIP: Osmium Utils Extras isn't installed");
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			context.runOnClient(mc -> mc.gui.setScreen(new MenuScreen()));
			context.waitTicks(5);
			List<String> labels = context.computeOnClient(mc -> ((MenuScreen) mc.gui.screen()).labels());
			System.out.println("[ExtrasMergeTest] menu: " + labels);
			context.takeScreenshot("extras-merged-menu");
			if (FabricLoader.getInstance().isModLoaded("osmiumutils-extras")) {
				// Its features have their own group, with key buttons where they have a key.
				int[] at = context.computeOnClient(mc -> {
					var b = ((MenuScreen) mc.gui.screen()).groupButton("Freecam");
					if (b == null || !b.getMessage().getString().equals("Extras")) {
						throw new AssertionError("FAILED: Freecam is not in a group called Extras");
					}
					return new int[] {b.getX() + b.getWidth() / 2, b.getY() + b.getHeight() / 2, mc.getWindow().getGuiScale()};
				});
				context.getInput().setCursorPos(at[0] * at[2], at[1] * at[2]);
				context.waitTicks(1);
				context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT);
				context.waitTicks(3);
				context.takeScreenshot("menu-extras-group");
				List<String> noKey = context.computeOnClient(mc -> List.of("Freecam", "Tracking", "Radar").stream()
						.filter(f -> ((MenuScreen) mc.gui.screen()).keyButton(f) == null).toList());
				if (!noKey.isEmpty()) {
					throw new AssertionError("FAILED: no key button for " + noKey);
				}
				System.out.println("[ExtrasMergeTest] PASS: the Extras have their own group with key buttons");
			}
			for (String want : List.of("Freecam|", "Tracking|", "Damage Preview|", "FPS & Ping|")) {
				if (labels.stream().noneMatch(l -> l.startsWith(want))) {
					throw new AssertionError("FAILED: no " + want + " in " + labels);
				}
			}
			if (labels.stream().distinct().count() != labels.size()) {
				throw new AssertionError("FAILED: a button is there twice: " + labels);
			}
			context.runOnClient(mc -> mc.gui.setScreen(new CommandsScreen(null)));
			context.waitTicks(5);
			context.takeScreenshot("extras-merged-commands");
			String rows = context.computeOnClient(mc -> CommandsScreen.rows().toString());
			if (!rows.contains("/unstuck") || !rows.contains("/packmixer")) {
				throw new AssertionError("FAILED: commands: " + rows);
			}
			System.out.println("[ExtrasMergeTest] PASS: the Extras' buttons and commands are in this mod's menu");
		}
	}
}
