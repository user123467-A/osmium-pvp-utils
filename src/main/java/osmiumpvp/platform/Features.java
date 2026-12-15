package osmiumpvp.platform;

/** Every feature's start-up, in menu order (the menu key comes first in Controls). */
final class Features {
	private Features() {
	}

	static void init() {
		Platform.setup();
		new osmiumpvp.menu.MyUtils().onInitializeClient();
		// With Osmium Utils installed it runs these (it has the same ones), so they don't exist twice.
		if (!Platform.merged()) {
			new osmiumpvp.packs.Packs().onInitializeClient();
			new osmiumpvp.damagepreview.DamagePreview().onInitializeClient();
			new osmiumpvp.tabinfo.TabInfo().onInitializeClient();
		}
		new osmiumpvp.potiontimer.PotionTimer().onInitializeClient();
		new osmiumpvp.armorhud.ArmorHud().onInitializeClient();
		new osmiumpvp.inventoryhud.InventoryHud().onInitializeClient();
		new osmiumpvp.totems.Totems().onInitializeClient();
		new osmiumpvp.potions.Potions().onInitializeClient();
		new osmiumpvp.arrows.Arrows().onInitializeClient();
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
