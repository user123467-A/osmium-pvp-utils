package osmiumpvp.test;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.level.ServerPlayer;
import osmiumpvp.healtiming.HealTiming;
import osmiumpvp.healtiming.HealTiming.Advice;
import osmiumpvp.healtiming.HealTiming.Kind;

/**
 * Heal Timing: sets health, hunger and items on the server and checks the icon: nothing when full, a notch apple a
 * second before danger, food once a steak
 * fits, a golden apple after losing hearts in a fight, a healing potion when about to die, a faded one from the
 * inventory, and the toggle key.
 */
public class HealTimingTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> osmiumpvp.healtiming.Settings.set(new osmiumpvp.healtiming.Settings()));
		TestKeys.bind(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			run(world, "gamemode survival @p");
			run(world, "gamerule minecraft:natural_health_regeneration false");
			run(world, "gamerule minecraft:spawn_mobs false");
			run(world, "kill @e[type=!player]");
			run(world, "clear @p");
			context.waitTicks(10);

			set(world, 20, 20, 5);
			expect(context, "full", null);

			// Losing 2.5 hearts a second at 5 hearts: in a second it's 3.75, under the 4-heart danger line, so the notch
			// apple shows a second early (blinking).
			run(world, "item replace entity @p hotbar.0 with minecraft:enchanted_golden_apple");
			set(world, 10, 20, 5);
			expect(context, "a second before danger", new Advice(Kind.NOTCH_APPLE, false, true));
			context.takeScreenshot("heal-timing-early");
			run(world, "clear @p");
			set(world, 20, 20, 5);
			context.waitTicks(130); // the fight is over (no damage for 6 seconds)

			run(world, "item replace entity @p hotbar.0 with minecraft:cooked_beef 8");
			set(world, 20, 15, 0);
			expect(context, "hunger 15, a steak doesn't fit yet", null);
			set(world, 20, 12, 0);
			expect(context, "hunger 12, a steak fits", new Advice(Kind.FOOD, false, false));
			context.takeScreenshot("heal-timing-food");

			run(world, "item replace entity @p hotbar.1 with minecraft:golden_apple 4");
			set(world, 14, 20, 0);
			expect(context, "lost 3 hearts in a fight", new Advice(Kind.GOLDEN_APPLE, false, false));
			context.takeScreenshot("heal-timing-golden-apple");

			run(world, "item replace entity @p hotbar.2 with minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
			set(world, 6, 20, 0);
			expect(context, "about to die", new Advice(Kind.POTION, false, false));
			context.takeScreenshot("heal-timing-potion");

			run(world, "clear @p");
			run(world, "item replace entity @p inventory.10 with minecraft:enchanted_golden_apple");
			set(world, 11, 20, 0);
			expect(context, "nearly in danger, notch apple only in the inventory", new Advice(Kind.NOTCH_APPLE, true, false));
			context.takeScreenshot("heal-timing-inventory");

			context.getInput().pressKey(InputConstants.KEY_R);
			context.waitTicks(5);
			expect(context, "after the toggle key", null);
			context.getInput().pressKey(InputConstants.KEY_R);
			context.waitTicks(5);
			if (!context.computeOnClient(mc -> HealTiming.enabled())) {
				throw new AssertionError("FAILED: the key didn't turn Heal Timing back on");
			}
			System.out.println("[HealTimingTest] PASS");
		}
	}

	private static void run(TestSingleplayerContext world, String command) {
		world.getServer().runCommand(command);
	}

	/** Health, hunger and saturation on the server. */
	private static void set(TestSingleplayerContext world, float health, int food, float saturation) {
		world.getServer().runOnServer(s -> {
			ServerPlayer p = s.getPlayerList().getPlayers().get(0);
			p.setHealth(health);
			p.getFoodData().setFoodLevel(food);
			p.getFoodData().setSaturation(saturation);
		});
	}

	private static void expect(ClientGameTestContext context, String what, Advice want) {
		context.waitTicks(10);
		Advice shown = context.computeOnClient(mc -> HealTiming.advice());
		System.out.println("[HealTimingTest] " + what + ": " + shown);
		if (want == null ? shown != null : !want.equals(shown)) {
			throw new AssertionError("FAILED: " + what + ": showed " + shown + ", wanted " + want);
		}
	}
}
