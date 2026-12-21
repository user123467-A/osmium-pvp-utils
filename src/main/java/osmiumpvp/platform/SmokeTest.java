package osmiumpvp.platform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.server.MinecraftServer;

/**
 * Development-only check for loaders and versions without in-game tests (left out of release jars).
 * Started with -Dosmiumpvp.smoketest=<name> (the runSmoke task): joins a test world, turns every feature on, opens
 * every screen, takes a screenshot of each into screenshots/, logs SMOKETEST PASS / FAIL and quits.
 * Anything that crashes the game shows up as a crash report instead.
 */
public final class SmokeTest {
	private static final String NAME = System.getProperty("osmiumpvp.smoketest", "smoke");
	private static final List<String> FAILED = new ArrayList<>();
	private static final Map<String, Runnable> MENU = new LinkedHashMap<>();
	private static final List<Step> STEPS = new ArrayList<>();
	private static int ticks;
	private static int next;
	private static boolean joining;

	private record Step(String name, Runnable action) {
	}

	private SmokeTest() {
	}

	public static void start() {
		log("started");
		step("setup", SmokeTest::setup);
		step("world", () -> {
		});
		step("menu", () -> open(new osmiumpvp.menu.MenuScreen()));
		if (Platform.merged()) {
			// Run with the Osmium Utils jar in run/mods: its menu must have this mod's buttons, each one once.
			step("merged-menu", () -> {
				try {
					Class<?> type = Class.forName("myutils.MenuScreen");
					var screen = (net.minecraft.client.gui.screens.Screen) type.getDeclaredConstructor().newInstance();
					open(screen);
					var labels = (java.util.List<?>) type.getMethod("labels").invoke(screen);
					System.out.println("[OsmiumSmoke] merged menu: " + labels);
					for (String button : MENU.keySet()) {
						// Every feature of this mod must be there, whatever version of Osmium Utils this is.
						String section = button.substring(0, button.indexOf('|') + 1);
						if (labels.stream().noneMatch(l -> l.toString().startsWith(section))) {
							throw new IllegalStateException("merged menu has no " + section + " " + labels);
						}
					}
					if (!labels.contains("Armor HUD|Settings") || !labels.contains("Crosshair Charge|Settings") || !labels.contains("Totem Counter|Settings")
							|| new java.util.HashSet<Object>(labels).size() != labels.size()) {
						throw new IllegalStateException("merged menu is wrong: " + labels);
					}
				} catch (ReflectiveOperationException e) {
					throw new IllegalStateException(e);
				}
			});
		}
		step("commands", () -> open(new osmiumpvp.menu.CommandsScreen(null)));
		step("pack-mixer", () -> open(osmiumpvp.packs.Ui.open(osmiumpvp.packs.Ui.Tab.PVP)));
		step("tweaks", () -> open(osmiumpvp.packs.Ui.open(osmiumpvp.packs.Ui.Tab.TWEAKS)));
		step("tweaks-particles", () -> {
			osmiumpvp.packs.TweaksScreen.section = osmiumpvp.packs.TweaksScreen.Section.PARTICLES;
			open(osmiumpvp.packs.Ui.open(osmiumpvp.packs.Ui.Tab.TWEAKS));
		});
		// Iron armor with the Silence trim in gold, and in diamond on the legs; the boots' real trim is hidden.
		step("tweaks-trims", () -> {
			for (String piece : new String[] {"head iron_helmet", "chest iron_chestplate", "legs iron_leggings", "feet iron_boots"}) {
				command("item replace entity @a armor." + piece.replace(" ", " with "));
			}
			command("item replace entity @a armor.feet with iron_boots[trim={pattern:\"minecraft:rib\",material:\"minecraft:redstone\"}]");
			osmiumpvp.packs.Tweaks.resetAll();
			for (var slot : osmiumpvp.packs.Tweaks.ARMOR) {
				osmiumpvp.packs.Tweaks.trim(slot).pattern = "minecraft:silence";
			}
			osmiumpvp.packs.Tweaks.trim(net.minecraft.world.entity.EquipmentSlot.LEGS).material = "minecraft:diamond";
			osmiumpvp.packs.Tweaks.trim(net.minecraft.world.entity.EquipmentSlot.FEET).pattern = osmiumpvp.packs.Tweaks.NO_TRIM;
			osmiumpvp.packs.TweaksScreen.section = osmiumpvp.packs.TweaksScreen.Section.TRIMS;
			open(osmiumpvp.packs.Ui.open(osmiumpvp.packs.Ui.Tab.TWEAKS));
		});
		step("texture-editor", () -> open(osmiumpvp.packs.Ui.open(osmiumpvp.packs.Ui.Tab.CREATE)));
		step("damage-preview-settings", () -> menu("Damage Preview|Settings"));
		step("tab-info-settings", () -> menu("Tab Info|Settings"));
		step("potion-timer-settings", () -> menu("Potion Timers|Settings"));
		step("armor-hud-settings", () -> menu("Armor HUD|Settings"));
		step("inventory-hud-settings", () -> menu("Inventory HUD|Settings"));
		step("totem-counter-settings", () -> menu("Totem Counter|Settings"));
		step("potion-counter-settings", () -> menu("Potion Counter|Settings"));
		step("arrow-counter-settings", () -> menu("Arrow Counter|Settings"));
		step("held-durability-settings", () -> menu("Held Durability|Settings"));
		step("hitboxes-settings", () -> menu("Hitboxes|Settings"));
		step("mace-preview-settings", () -> menu("Mace Preview|Settings"));
		step("heal-timing-settings", () -> menu("Heal Timing|Settings"));
		step("block-highlight-settings", () -> menu("Block Highlight|Settings"));
		step("pick-blocks", () -> open(new osmiumpvp.blockhighlight.PickScreen(null)));
		step("fps-ping-settings", () -> menu("FPS & Ping|Settings"));
		step("coordinates-settings", () -> {
			osmiumpvp.coords.Coords.setEnabled(true);
			osmiumpvp.coords.Settings.get().otherDimension = true;
			menu("Coordinates|Settings");
		});
		step("free-look-settings", () -> {
			if (Platform.runsHere("freelook.FreeLook")) { // else Osmium Utils runs it, and this screen is never opened
				menu("Free Look|Settings");
			}
		});
		// Starts free look with its key, then turns the mouse: the camera goes around, the player stays.
		step("free-look-start", () -> {
			open(null);
			osmiumpvp.freelook.Settings.get().toggle = true;
			for (var key : Minecraft.getInstance().options.keyMappings) {
				if (key.getName().equals("key.osmiumpvp.freelook.look")) {
					var code = com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.period");
					key.setKey(code);
					net.minecraft.client.KeyMapping.resetMapping();
					net.minecraft.client.KeyMapping.click(code);
				}
			}
		});
		step("free-look", () -> {
			var player = Minecraft.getInstance().player;
			float yaw = player.getYRot();
			if (!Platform.runsHere("freelook.FreeLook")) {
				return; // Osmium Utils runs it
			}
			player.turn(900, 100);
			if (!osmiumpvp.freelook.FreeLook.active() || player.getYRot() != yaw) {
				throw new IllegalStateException("free look: active " + osmiumpvp.freelook.FreeLook.active() + ", player turned from " + yaw + " to " + player.getYRot());
			}
		});
		step("free-look-end", () -> {
			osmiumpvp.freelook.Settings.get().toggle = false;
		});
		step("saturation-settings", () -> {
			open(null);
			menu("Saturation|Settings");
		});
		// 11 hunger, 6.5 saturation and steak in hand: gold outlines with the see-through preview to their left.
		step("saturation", () -> {
			open(null);
			command("item replace entity @a weapon.mainhand with cooked_beef 5");
			MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
			server.execute(() -> {
				var food = server.getPlayerList().getPlayers().get(0).getFoodData();
				food.setFoodLevel(11);
				food.setSaturation(6.5f);
			});
			osmiumpvp.saturation.Saturation.forceFlash = 1;
		});
		step("saturation-tooltip", () -> open(new Screen(net.minecraft.network.chat.Component.literal("Saturation")) {
			@Override
			public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
				super.extractRenderState(g, mouseX, mouseY, delta);
				g.setTooltipForNextFrame(this.font, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COOKED_CHICKEN), 40, 60);
			}
		}));
		step("saturation-done", () -> {
			open(null);
			osmiumpvp.saturation.Saturation.forceFlash = -1;
			command("item replace entity @a weapon.mainhand with diamond_sword");
		});
		// A husk in reach (red box), one too far (white), one behind a wall (hidden); outlined blocks, one of them behind the wall.
		step("world-lines-setup", () -> {
			open(null);
			osmiumpvp.hitboxes.Hitboxes.setEnabled(true);
			osmiumpvp.fpsping.FpsPing.setEnabled(true);
			osmiumpvp.blockhighlight.Settings.get().blocks.put("minecraft:obsidian", 0xFF00FFFF);
			osmiumpvp.blockhighlight.Settings.get().blocks.put("minecraft:chest", 0xFFFF00FF);
			osmiumpvp.blockhighlight.BlockHighlight.blocksChanged();
			command("execute at @p run fill ~-9 180 ~-9 ~9 180 ~9 minecraft:stone");
			command("execute at @p run fill ~-9 181 ~-9 ~9 186 ~9 minecraft:air");
			command("execute as @p at @s align xz run tp @s ~0.5 181 ~0.5 0 10");
			command("execute at @p run summon husk ~ 181 ~2.5 {NoAI:1b,Silent:1b}");
			command("execute at @p run summon husk ~2.5 181 ~6 {NoAI:1b,Silent:1b}");
			command("execute at @p run fill ~-4 181 ~4 ~-2 183 ~4 minecraft:stone");
			command("execute at @p run summon husk ~-3 181 ~6 {NoAI:1b,Silent:1b}");
			command("execute at @p run setblock ~-4 181 ~6 minecraft:obsidian");
			command("execute at @p run setblock ~4 181 ~5 minecraft:obsidian");
			command("execute at @p run setblock ~4 182 ~5 minecraft:chest");
		});
		step("hitbox-colors", () -> open(new osmiumpvp.common.ColorScreen("Hitbox colors", null, List.of(
				new osmiumpvp.common.ColorScreen.Entry("Normal", () -> osmiumpvp.hitboxes.Settings.get().color,
						c -> osmiumpvp.hitboxes.Settings.get().color = c, osmiumpvp.hitboxes.Hitboxes.WHITE)), () -> {
				})));
		step("world-lines", () -> {
			open(null);
			osmiumpvp.blockhighlight.Settings.get().range = osmiumpvp.blockhighlight.Settings.INFINITE;
			clearChat();
			if (osmiumpvp.blockhighlight.BlockHighlight.marks().size() != 3) {
				throw new IllegalStateException("highlighted " + osmiumpvp.blockhighlight.BlockHighlight.marks());
			}
			int red = 0;
			int white = 0;
			for (var e : Minecraft.getInstance().level.entitiesForRendering()) {
				if (e.getY() > 180 && osmiumpvp.hitboxes.Hitboxes.shows(Minecraft.getInstance(), e)) {
					if (osmiumpvp.hitboxes.Hitboxes.canHit(Minecraft.getInstance(), e)) {
						red++;
					} else {
						white++;
					}
				}
			}
			if (red != 1 || white != 2) {
				throw new IllegalStateException("hitboxes: " + red + " red, " + white + " white");
			}
		});
		// From a ledge with a mace: three husks, red (armor), green (bare) and yellow (totem).
		step("mace-preview-setup", () -> {
			open(null);
			osmiumpvp.hitboxes.Hitboxes.setEnabled(false);
			osmiumpvp.inventoryhud.InventoryHud.setEnabled(false);
			osmiumpvp.damagepreview.DamagePreview.setEnabled(false);
			osmiumpvp.macepreview.Settings.get().mobs = true;
			osmiumpvp.macepreview.MacePreview.setEnabled(true);
			command("kill @e[type=husk]");
			command("execute at @p run fill ~-9 180 ~-9 ~9 180 ~9 minecraft:stone");
			command("execute at @p run fill ~-9 181 ~-9 ~9 189 ~9 minecraft:air");
			command("execute at @p run setblock ~ 189 ~ minecraft:stone");
			command("execute as @p at @s align xz run tp @s ~0.5 190 ~0.5 0 50");
			command("execute at @p run summon husk ~2 181 ~6 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"armor\"]}");
			command("execute at @p run summon husk ~ 181 ~6 {NoAI:1b,Silent:1b,PersistenceRequired:1b}");
			command("execute at @p run summon husk ~-2 181 ~6 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"totem\"]}");
			for (String piece : List.of("head with minecraft:netherite_helmet", "chest with minecraft:netherite_chestplate",
					"legs with minecraft:netherite_leggings", "feet with minecraft:netherite_boots")) {
				command("item replace entity @e[tag=armor] armor." + piece + "[enchantments={protection:4}]");
			}
			command("item replace entity @e[tag=totem] weapon.offhand with minecraft:totem_of_undying");
			command("item replace entity @p weapon.mainhand with minecraft:mace");
		});
		step("mace-preview", () -> {
			clearChat();
			var got = osmiumpvp.macepreview.MacePreview.marks().stream().filter(m -> m.target().getY() > 180 && m.target().getY() < 182).map(m -> m.verdict().name()).sorted().toList();
			if (!got.equals(List.of("DIES", "SURVIVES", "TOTEM"))) {
				throw new IllegalStateException("mace preview: " + got);
			}
		});
		step("mace-preview-done", () -> {
			osmiumpvp.macepreview.MacePreview.setEnabled(false);
			osmiumpvp.damagepreview.DamagePreview.setEnabled(true);
			command("execute as @p at @s run tp @s ~ 181 ~ 0 10");
		});
		// Heal Timing: a healing potion in the hotbar at 4 hearts should show the potion outline by the crosshair.
		step("heal-timing-setup", () -> {
			open(null);
			osmiumpvp.healtiming.HealTiming.setEnabled(true);
			command("item replace entity @p hotbar.0 with minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}]");
			command("effect give @p minecraft:instant_damage 1 1");
		});
		step("heal-timing", () -> {
			var advice = osmiumpvp.healtiming.HealTiming.advice();
			if (advice == null || advice.kind() != osmiumpvp.healtiming.HealTiming.Kind.POTION) {
				throw new IllegalStateException("heal timing: " + advice);
			}
		});
		step("heal-timing-done", () -> command("effect give @p minecraft:instant_health 1 1"));
		step("hud", () -> {
			open(null);
			command("effect give @p minecraft:strength 95 1");
			command("effect give @p minecraft:speed 170 1");
			command("item replace entity @p armor.head with minecraft:diamond_helmet");
			command("item replace entity @p armor.chest with minecraft:diamond_chestplate");
			command("give @p minecraft:totem_of_undying 3");
			command("give @p minecraft:splash_potion[potion_contents={potion:\"minecraft:strong_healing\"}] 5");
			command("item replace entity @p inventory.0 with minecraft:golden_apple 12");
			command("item replace entity @p inventory.4 with minecraft:ender_pearl 16");
			command("item replace entity @p inventory.10 with minecraft:bow");
			command("item replace entity @p inventory.18 with minecraft:arrow 64");
			osmiumpvp.potiontimer.PotionTimer.setEnabled(true);
			osmiumpvp.armorhud.ArmorHud.setEnabled(true);
			osmiumpvp.totems.Totems.setEnabled(true);
			osmiumpvp.potions.Potions.setEnabled(true);
			osmiumpvp.arrows.Arrows.setEnabled(true);
			osmiumpvp.inventoryhud.InventoryHud.setEnabled(true);
			osmiumpvp.inventoryhud.Settings.get().opacity = 1f;
		});
		// The same with the command lines cleared from chat, so the boxes behind it show.
		step("hud-clean", SmokeTest::clearChat);
		// Half see-through inventory HUD: items and frame should both fade.
		step("inventory-hud-faded", () -> {
			clearChat();
			osmiumpvp.inventoryhud.Settings.get().opacity = 0.4f;
		});
		step("fire-particles", () -> {
			open(null);
			osmiumpvp.packs.Tweaks.previewFire();
			command("execute at @p run particle minecraft:flame ~ ~1 ~2 0.3 0.3 0.3 0 40");
		});
		step("damage-preview", () -> {
			command("execute as @p at @s facing entity @e[type=husk,limit=1,sort=nearest] eyes run tp @s ~ ~ ~ ~ ~");
		});
		step("tab-info-on-self", () -> {
			osmiumpvp.tabinfo.TabInfo.forceTarget(Minecraft.getInstance().player);
			Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
		});
		// OSMIUM_SMOKE_ONLY=saturation runs just the steps whose name starts with that (and the setup).
		String only = System.getenv("OSMIUM_SMOKE_ONLY");
		if (only != null && !only.isBlank()) {
			STEPS.removeIf(s -> !s.name().startsWith(only) && !s.name().equals("setup") && !s.name().equals("world"));
		}
		Platform.onTick(SmokeTest::tick);
	}

	private static void setup() {
		Minecraft mc = Minecraft.getInstance();
		for (Consumer<BiConsumer<Supplier<String>, Runnable>> menu : menus()) {
			menu.accept((label, action) -> MENU.put(label.get(), action));
		}
		log("menu buttons: " + MENU.keySet());
		// Keep running (no pause menu in the screenshots) when the window isn't in front.
		mc.options.pauseOnLostFocus = false;
		command("time set day");
		command("gamemode survival @a");
		command("execute as @p at @s run tp @s ~ ~ ~ 0 0");
		command("execute at @p run summon husk ~ ~ ~4 {NoAI:1b}");
		command("execute at @p run summon villager ~2 ~ ~5 {NoAI:1b}");
		command("item replace entity @a weapon.mainhand with diamond_sword");
		command("item replace entity @a armor.chest with diamond_chestplate");
		command("item replace entity @a weapon.offhand with fishing_rod");
	}

	@SuppressWarnings({"unchecked", "rawtypes"})
	private static List<Consumer<BiConsumer<Supplier<String>, Runnable>>> menus() {
		return (List) Platform.entrypoints("osmiumpvp_menu", Consumer.class);
	}

	private static int waiting;

	private static void tick(Minecraft mc) {
		if (mc.player == null || mc.level == null) {
			// Join from the title screen, or from whatever first screen the game opened (e.g. after
			// another version rewrote options.txt) once loading is done.
			if (!joining && mc.gui.overlay() == null && (mc.gui.screen() instanceof TitleScreen || ++waiting > 100)) {
				log("joining from " + (mc.gui.screen() == null ? "no screen" : mc.gui.screen().getClass().getName()));
				joining = true;
				joinWorld(mc);
			}
			return;
		}
		ticks++;
		// Each step: run at its start, screenshot 15 ticks later, next step 25 ticks after the start.
		int at = 60 + next * 25;
		if (next < STEPS.size() && ticks == at) {
			Step s = STEPS.get(next);
			try {
				s.action().run();
				log("ok: " + s.name());
			} catch (Throwable t) {
				FAILED.add(s.name());
				log("FAIL: " + s.name() + ": " + t);
				t.printStackTrace();
			}
		} else if (next < STEPS.size() && ticks == at + 15) {
			screenshot(mc, STEPS.get(next).name());
			next++;
		} else if (next == STEPS.size() && ticks == at + 10) {
			log(FAILED.isEmpty() ? "SMOKETEST PASS" : "SMOKETEST FAIL " + FAILED);
			mc.stop();
		}
	}

	// Opens the "smoke" world, creating a flat creative-commands world the first time.
	private static void joinWorld(Minecraft mc) {
		String id = "smoke-" + NAME;
		if (mc.getLevelSource().levelExists(id)) {
			mc.createWorldOpenFlows().openWorld(id, () -> mc.gui.setScreen(new TitleScreen()));
			return;
		}
		//? if >=26.1 {
		LevelSettings settings = new LevelSettings(id, GameType.SURVIVAL,
				new LevelSettings.DifficultySettings(Difficulty.EASY, false, false), true, WorldDataConfiguration.DEFAULT);
		//?} elif >=1.21.11 {
		/*LevelSettings settings = new LevelSettings(id, GameType.SURVIVAL, false, Difficulty.EASY, true,
				new net.minecraft.world.level.gamerules.GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT);
		*///?} elif >=1.21.2 {
		/*LevelSettings settings = new LevelSettings(id, GameType.SURVIVAL, false, Difficulty.EASY, true,
				new net.minecraft.world.level.GameRules(WorldDataConfiguration.DEFAULT.enabledFeatures()), WorldDataConfiguration.DEFAULT);
		*///?} else {
		/*LevelSettings settings = new LevelSettings(id, GameType.SURVIVAL, false, Difficulty.EASY, true,
				new net.minecraft.world.level.GameRules(), WorldDataConfiguration.DEFAULT);
		*///?}
		mc.createWorldOpenFlows().createFreshLevel(id, settings, SelectWorldScreen.TEST_OPTIONS,
				WorldPresets::createTestWorldDimensions, new TitleScreen());
	}

	private static void clearChat() {
		Minecraft mc = Minecraft.getInstance();
		mc.gui.hud.getChat().clearMessages(false);
	}

	private static void step(String name, Runnable action) {
		STEPS.add(new Step(name, action));
	}

	private static void open(Screen screen) {
		Minecraft.getInstance().gui.setScreen(screen);
	}

	private static void menu(String label) {
		Runnable action = MENU.get(label);
		if (action == null) {
			throw new IllegalStateException("no menu button " + label);
		}
		action.run();
	}

	private static void command(String command) {
		MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
		server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
	}

	private static void screenshot(Minecraft mc, String step) {
		//? if >=26.2 {
		var target = mc.gameRenderer.mainRenderTarget();
		//?} else {
		/*var target = mc.getMainRenderTarget();
		*///?}
		//? if >=1.21.6 {
		Screenshot.grab(mc.gameDirectory, NAME + "-" + step + ".png", target, 1, message -> {
		});
		//?} else {
		/*Screenshot.grab(mc.gameDirectory, NAME + "-" + step + ".png", target, message -> {
		});
		*///?}
	}

	private static void log(String message) {
		System.out.println("[OsmiumSmoke " + NAME + "] " + message);
	}
}
