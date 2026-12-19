package osmiumpvp.test;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import osmiumpvp.totems.Settings;
import osmiumpvp.totems.Totems;

/**
 * Pops a real totem (damage on the server with one in the offhand) and checks the pop is counted from the
 * server's packet, your totem count follows the server's inventory, the count shows above a head, and dying
 * or a death message resets the count.
 */
public class TotemTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> Settings.set(new Settings()));
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			var server = world.getServer();
			context.waitTicks(40);
			server.runCommand("gamemode survival @p");
			server.runCommand("clear @p");
			server.runCommand("item replace entity @p weapon.offhand with minecraft:totem_of_undying");
			server.runCommand("give @p minecraft:totem_of_undying 2");
			context.waitTicks(10);
			int own = context.computeOnClient(mc -> Totems.ownTotems(mc.player));
			if (own != 3) {
				throw new AssertionError("FAILED: own totems " + own + ", expected 3");
			}

			server.runCommand("damage @p 100 minecraft:generic");
			context.waitTicks(20);
			int pops = context.computeOnClient(mc -> Totems.pops(mc.player.getUUID()));
			int ownAfter = context.computeOnClient(mc -> Totems.ownTotems(mc.player));
			int serverTotems = server.computeOnServer(s -> s.getPlayerList().getPlayers().get(0).getInventory().countItem(Items.TOTEM_OF_UNDYING));
			boolean alive = context.computeOnClient(mc -> mc.player.isAlive());
			System.out.println("[TotemTest] after pop: pops=" + pops + " own=" + ownAfter + " server=" + serverTotems + " alive=" + alive);
			if (!alive || pops != 1) {
				throw new AssertionError("FAILED: totem pop not counted (pops " + pops + ", alive " + alive + ")");
			}
			if (ownAfter != 2 || serverTotems != 2) {
				throw new AssertionError("FAILED: own totems " + ownAfter + ", server has " + serverTotems);
			}
			context.takeScreenshot("totem-popped");

			// A second pop from the inventory: move one to the offhand first.
			server.runCommand("item replace entity @p weapon.offhand with minecraft:totem_of_undying");
			server.runCommand("clear @p minecraft:totem_of_undying 1");
			context.waitTicks(5);
			server.runCommand("damage @p 100 minecraft:generic");
			context.waitTicks(20);
			pops = context.computeOnClient(mc -> Totems.pops(mc.player.getUUID()));
			if (pops != 2) {
				throw new AssertionError("FAILED: second pop not counted, pops " + pops);
			}
			System.out.println("[TotemTest] PASS: pops counted from the server's packets, own count follows the inventory");

			// Above heads only: the count over the player (yourself here, in third person) and no list in the side box.
			context.runOnClient(mc -> {
				Settings.get().list = false;
				Settings.get().aboveHead = true;
				Totems.showOnSelf = true;
				mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
			});
			context.waitTicks(60); // past the totem animation
			context.takeScreenshot("totem-above-head");
			context.runOnClient(mc -> {
				Totems.showOnSelf = false;
				mc.options.setCameraType(CameraType.FIRST_PERSON);
				Settings.get().list = true;
			});

			// Death messages in chat reset the count of the player they name first.
			String name = context.computeOnClient(mc -> mc.player.getName().getString());
			int[] counts = context.computeOnClient(mc -> {
				int a, b, c, d;
				Totems.onChat(Component.literal(name + " killed Bob"));
				a = Totems.pops(mc.player.getUUID());
				Totems.onChat(Component.literal("Bob was slain by " + name));
				b = Totems.pops(mc.player.getUUID());
				Totems.onChat(Component.literal("§c[VIP] " + name + "§7 was shot by Bob"));
				c = Totems.pops(mc.player.getUUID());
				Totems.onEntityEvent(mc.player, Totems.EVENT_TOTEM);
				Totems.onChat(Component.translatable("death.attack.player", Component.literal(name), Component.literal("Bob")));
				d = Totems.pops(mc.player.getUUID());
				Totems.onEntityEvent(mc.player, Totems.EVENT_TOTEM);
				Totems.onEntityEvent(mc.player, Totems.EVENT_TOTEM);
				return new int[] {a, b, c, d};
			});
			System.out.println("[TotemTest] chat: " + java.util.Arrays.toString(counts));
			if (counts[0] != 2 || counts[1] != 2 || counts[2] != 0 || counts[3] != 0) {
				throw new AssertionError("FAILED: death messages, counts " + java.util.Arrays.toString(counts) + ", expected [2, 2, 0, 0]");
			}
			System.out.println("[TotemTest] PASS: death messages reset the count");

			// Death resets the count.
			server.runCommand("clear @p");
			context.waitTicks(5);
			server.runCommand("kill @p");
			context.waitTicks(20);
			pops = context.computeOnClient(mc -> Totems.pops(mc.player.getUUID()));
			context.takeScreenshot("totem-after-death");
			if (pops != 0) {
				throw new AssertionError("FAILED: death did not reset the count, pops " + pops);
			}
			context.runOnClient(mc -> mc.player.respawn());
			context.waitTicks(20);
			System.out.println("[TotemTest] PASS: dying resets the count");
		}
	}
}
