package osmiumpvp.platform;

/** Every feature's start-up, in menu order (the menu key comes first in Controls). */
final class Features {
	private Features() {
	}

	static void init() {
		Platform.setup();
		new osmiumpvp.menu.MyUtils().onInitializeClient();
		// With Osmium Utils installed it runs the features it has too, so they don't exist twice. Each one is
		// checked by itself (Platform.runsHere), so one that version doesn't have still runs here.
		if (Platform.runsHere("statshud.Tweaks")) {
			new osmiumpvp.packs.Packs().onInitializeClient();
		}
		if (Platform.runsHere("tabinfo.TabInfo")) {
			new osmiumpvp.tabinfo.TabInfo().onInitializeClient();
		}
		if (Platform.runsHere("fpsping.FpsPing")) {
			new osmiumpvp.fpsping.FpsPing().onInitializeClient();
		}
		if (Platform.runsHere("coords.Coords")) {
			new osmiumpvp.coords.Coords().onInitializeClient();
		}
		if (Platform.runsHere("freelook.FreeLook")) {
			new osmiumpvp.freelook.FreeLook().onInitializeClient();
		}
		if (Platform.runsHere("saturation.Saturation")) {
			new osmiumpvp.saturation.Saturation().onInitializeClient();
		}
		if (Platform.runsHere("damagepreview.DamagePreview")) {
			new osmiumpvp.damagepreview.DamagePreview().onInitializeClient();
		} else {
			// Osmium Utils' Damage Preview has no crosshair text, so that part still runs here.
			osmiumpvp.damagepreview.DamagePreview.initCrosshair();
		}
		new osmiumpvp.potiontimer.PotionTimer().onInitializeClient();
		new osmiumpvp.armorhud.ArmorHud().onInitializeClient();
		new osmiumpvp.inventoryhud.InventoryHud().onInitializeClient();
		new osmiumpvp.totems.Totems().onInitializeClient();
		new osmiumpvp.potions.Potions().onInitializeClient();
		new osmiumpvp.arrows.Arrows().onInitializeClient();
		new osmiumpvp.helddurability.HeldDurability().onInitializeClient();
		new osmiumpvp.hitboxes.Hitboxes().onInitializeClient();
		new osmiumpvp.macepreview.MacePreview().onInitializeClient();
		new osmiumpvp.healtiming.HealTiming().onInitializeClient();
		new osmiumpvp.blockhighlight.BlockHighlight().onInitializeClient();
		// Development-only smoke test (see SmokeTest, which isn't in release jars).
		if (System.getProperty("osmiumpvp.smoketest") != null) {
			try {
				Class.forName("osmiumpvp.platform.SmokeTest").getMethod("start").invoke(null);
			} catch (ReflectiveOperationException e) {
				throw new IllegalStateException(e);
			}
		}
	}
}
