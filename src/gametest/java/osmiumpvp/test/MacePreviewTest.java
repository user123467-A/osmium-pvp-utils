package osmiumpvp.test;

import java.util.List;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import osmiumpvp.damagepreview.DamageCalc;
import osmiumpvp.macepreview.MacePreview;
import osmiumpvp.macepreview.MacePreview.Verdict;
import osmiumpvp.macepreview.Settings;

/**
 * Mace Preview: reads the color while still standing on a ledge, then really drops and smashes, and checks on the server
 * that the target died or lived as promised. Also exact damage, who gets no box, and the key.
 */
public class MacePreviewTest implements FabricClientGameTest {
	private static final String MACE = "minecraft:mace";
	private static final String[] ARMOR = {"head with minecraft:netherite_helmet", "chest with minecraft:netherite_chestplate",
			"legs with minecraft:netherite_leggings", "feet with minecraft:netherite_boots"};

	@Override
	public void runTest(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			Settings.set(new Settings());
			Settings.get().mobs = true;
		});
		TestKeys.bind(context);
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			context.waitTicks(40);
			run(world, "gamemode survival @p");
			run(world, "time set noon");
			run(world, "gamerule minecraft:spawn_mobs false");
			run(world, "kill @e[type=!player]");
			run(world, "fill -12 100 -12 12 100 12 minecraft:stone");
			context.getInput().pressKey(InputConstants.KEY_APOSTROPHE);
			context.waitTicks(3);
			if (!context.computeOnClient(mc -> MacePreview.enabled())) {
				throw new AssertionError("FAILED: the key didn't turn Mace Preview on");
			}

			drop(context, world, "bare", 10, MACE, false, false, Verdict.DIES);
			drop(context, world, "armor, low", 18, MACE, true, false, Verdict.SURVIVES);
			drop(context, world, "armor, high", 45, MACE, true, false, Verdict.DIES);
			drop(context, world, "armor, low, Density", 18, MACE + "[enchantments={density:5}]", true, false, Verdict.DIES);
			drop(context, world, "armor, totem", 45, MACE, true, true, Verdict.TOTEM);
			exact(context, world, MACE);
			exact(context, world, MACE + "[enchantments={density:5}]");
			exact(context, world, MACE + "[enchantments={breach:4}]");
			hidden(context, world);
			overview(context, world);
		}
		// Back to how a new player has them, for MenuTest.
		context.runOnClient(mc -> {
			MacePreview.setEnabled(false);
			Settings.set(new Settings());
			osmiumpvp.damagepreview.DamagePreview.setEnabled(true);
		});
	}

	private static void run(TestSingleplayerContext world, String command) {
		world.getServer().runCommand(command);
	}

	/** A husk on the ground and you on a one-block ledge above it, beside it enough to look past the ledge. */
	private static void setUp(ClientGameTestContext context, TestSingleplayerContext world, int height, String mace, boolean armor, boolean totem) {
		run(world, "kill @e[type=!player]");
		run(world, "fill 0 101 0 0 180 0 minecraft:air");
		run(world, "setblock 0 " + (100 + height) + " 0 minecraft:stone");
		run(world, "tp @p 1.2 " + (101 + height) + " 0.5 -90 85");
		run(world, "item replace entity @p weapon.mainhand with " + mace);
		run(world, "effect give @p minecraft:instant_health 1 10");
		context.waitTicks(25);
		summon(world, "2.5 101 0.5", armor, totem);
		context.waitTicks(40);
	}

	private static void summon(TestSingleplayerContext world, String at, boolean armor, boolean totem) {
		run(world, "summon minecraft:husk " + at + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"new\"]}");
		if (armor) {
			for (String piece : ARMOR) {
				run(world, "item replace entity @e[tag=new] armor." + piece + "[enchantments={protection:4}]");
			}
		}
		if (totem) {
			run(world, "item replace entity @e[tag=new] weapon.offhand with minecraft:totem_of_undying");
		}
		run(world, "tag @e[tag=new] remove new");
	}

	private static LivingEntity husk(net.minecraft.client.Minecraft mc) {
		for (var e : mc.level.entitiesForRendering()) {
			if (e.getType() == EntityTypes.HUSK) {
				return (LivingEntity) e;
			}
		}
		throw new AssertionError("FAILED: no husk on the client");
	}

	private static List<Verdict> verdicts(ClientGameTestContext context) {
		return context.computeOnClient(mc -> MacePreview.marks().stream().map(MacePreview.Mark::verdict).toList());
	}

	private static void expect(ClientGameTestContext context, String what, List<Verdict> want) {
		List<Verdict> got = verdicts(context);
		System.out.println("[MacePreviewTest] " + what + ": " + got);
		if (!got.equals(want)) {
			throw new AssertionError("FAILED: " + what + ": " + got + ", wanted " + want);
		}
	}

	/** Takes the ledge away and attacks as soon as the husk is in reach. Returns {how far you fell, predicted damage for that}. */
	private static double[] fallAndHit(ClientGameTestContext context, TestSingleplayerContext world, int height) {
		run(world, "setblock 0 " + (100 + height) + " 0 minecraft:air");
		for (int i = 0; i < 200; i++) {
			double[] hit = context.computeOnClient(mc -> {
				LivingEntity husk = husk(mc);
				if (mc.player.onGround() || !mc.player.isWithinEntityInteractionRange(husk, 0)) {
					return null;
				}
				double fall = mc.player.fallDistance;
				double damage = DamageCalc.smash(mc.player, husk, fall, true);
				mc.gameMode.attack(mc.player, husk);
				return new double[] {fall, damage};
			});
			if (hit != null) {
				context.waitTicks(8);
				return hit;
			}
			context.waitTicks(1);
		}
		throw new AssertionError("FAILED: never got in reach");
	}

	private static float serverHealth(TestSingleplayerContext world) {
		return world.getServer().computeOnServer(s -> {
			var husks = s.overworld().getEntities(EntityTypes.HUSK, LivingEntity::isAlive);
			return husks.isEmpty() ? 0f : husks.get(0).getHealth();
		});
	}

	private static void drop(ClientGameTestContext context, TestSingleplayerContext world, String what, int height, String mace,
			boolean armor, boolean totem, Verdict want) {
		setUp(context, world, height, mace, armor, totem);
		expect(context, what + " from " + height, List.of(want));
		context.takeScreenshot("mace-" + what.replace(", ", "-").replace(' ', '-').toLowerCase());
		double[] hit = fallAndHit(context, world, height);
		float left = serverHealth(world);
		boolean totemLeft = world.getServer().computeOnServer(s -> s.overworld().getEntities(EntityTypes.HUSK, LivingEntity::isAlive)
				.stream().anyMatch(h -> !h.getOffhandItem().isEmpty()));
		System.out.println("[MacePreviewTest] " + what + ": fell " + hit[0] + ", predicted " + hit[1] + ", health left " + left);
		if ((want == Verdict.DIES) != (left <= 0) || want == Verdict.TOTEM && totemLeft) {
			throw new AssertionError("FAILED: " + what + " said " + want + " but the husk has " + left + " health, totem left " + totemLeft);
		}
	}

	private static void exact(ClientGameTestContext context, TestSingleplayerContext world, String mace) {
		setUp(context, world, 25, mace, true, false);
		run(world, "attribute @e[type=husk,limit=1] minecraft:max_health base set 1000");
		run(world, "data modify entity @e[type=husk,limit=1] Health set value 1000f");
		context.waitTicks(5);
		double[] hit = fallAndHit(context, world, 25);
		float lost = 1000 - serverHealth(world);
		System.out.println("[MacePreviewTest] " + mace + ": fell " + hit[0] + ", predicted " + hit[1] + ", server " + lost);
		if (Math.abs(lost - hit[1]) > 0.05) {
			throw new AssertionError("FAILED: predicted " + hit[1] + " damage, the server did " + lost);
		}
	}

	private static void hidden(ClientGameTestContext context, TestSingleplayerContext world) {
		setUp(context, world, 10, MACE, false, false);
		expect(context, "in the open", List.of(Verdict.DIES));
		run(world, "fill 1 104 -1 4 104 2 minecraft:stone");
		context.waitTicks(5);
		expect(context, "under a roof", List.of());
		context.takeScreenshot("mace-under-roof");
		run(world, "fill 1 104 -1 4 104 2 minecraft:air");
		run(world, "effect give @e[type=husk] minecraft:invisibility 100");
		context.waitTicks(5);
		expect(context, "invisible", List.of());
		run(world, "effect clear @e[type=husk]");
		run(world, "item replace entity @p weapon.mainhand with minecraft:netherite_sword");
		context.waitTicks(5);
		expect(context, "holding a sword", List.of());
		run(world, "item replace entity @p weapon.mainhand with " + MACE);
		context.runOnClient(mc -> Settings.get().mobs = false);
		context.waitTicks(5);
		expect(context, "players only", List.of());
		context.runOnClient(mc -> Settings.get().mobs = true);
	}

	/** All three colors at once, then player models up close, for the pictures. */
	private static void overview(ClientGameTestContext context, TestSingleplayerContext world) {
		setUp(context, world, 18, MACE, true, false);
		summon(world, "5.5 101 -2.5", false, false);
		summon(world, "5.5 101 3.5", false, true);
		run(world, "tp @p 1.2 119 0.5 -90 75");
		context.waitTicks(20);
		List<Verdict> got = verdicts(context).stream().sorted().toList();
		context.takeScreenshot("mace-overview");
		if (!got.equals(List.of(Verdict.DIES, Verdict.SURVIVES, Verdict.TOTEM))) {
			throw new AssertionError("FAILED: three husks show " + got);
		}
		// Mannequins look like players. From left to right: survives, dies, totem.
		context.runOnClient(mc -> osmiumpvp.damagepreview.DamagePreview.setEnabled(false));
		run(world, "kill @e[type=!player]");
		run(world, "setblock 0 118 0 minecraft:air");
		run(world, "setblock 0 108 0 minecraft:stone");
		run(world, "tp @p 1.2 109 0.5 -90 50");
		for (int i = 0; i < 3; i++) {
			run(world, "summon minecraft:mannequin 7.5 101 " + (-2 + i * 2.5) + " {Rotation:[90f,0f],Tags:[\"new\"]}");
			if (i == 0) {
				for (String piece : ARMOR) {
					run(world, "item replace entity @e[tag=new] armor." + piece + "[enchantments={protection:4}]");
				}
			} else if (i == 1) {
				run(world, "item replace entity @e[tag=new] armor.chest with minecraft:diamond_chestplate");
			} else {
				run(world, "item replace entity @e[tag=new] weapon.offhand with minecraft:totem_of_undying");
			}
			run(world, "tag @e[tag=new] remove new");
		}
		context.waitTicks(30);
		context.takeScreenshot("mace-players");
		got = verdicts(context).stream().sorted().toList();
		run(world, "item replace entity @p weapon.mainhand with minecraft:air");
		context.waitTicks(5);
		context.takeScreenshot("mace-players-off");
		if (!got.equals(List.of(Verdict.DIES, Verdict.SURVIVES, Verdict.TOTEM))) {
			throw new AssertionError("FAILED: three mannequins show " + got);
		}
		System.out.println("[MacePreviewTest] PASS");
	}
}
