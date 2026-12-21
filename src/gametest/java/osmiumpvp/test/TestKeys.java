package osmiumpvp.test;

import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.KeyMapping;

/**
 * Osmium PvP Utils keys start unbound for players, so tests bind the keys they press first.
 * These are the keys the tests were written for.
 */
final class TestKeys {
	static final Map<String, Integer> KEYS = Map.ofEntries(
			Map.entry("key.osmiumpvp.menu.open", InputConstants.KEY_M),
			Map.entry("key.osmiumpvp.packs.tweaks", InputConstants.KEY_K),
			Map.entry("key.osmiumpvp.damagepreview.toggle", InputConstants.KEY_O),
			Map.entry("key.osmiumpvp.damagepreview.settings", InputConstants.KEY_N),
			Map.entry("key.osmiumpvp.tabinfo.toggle", InputConstants.KEY_I),
			Map.entry("key.osmiumpvp.tabinfo.screen", InputConstants.KEY_U),
			Map.entry("key.osmiumpvp.potiontimer.toggle", InputConstants.KEY_G),
			Map.entry("key.osmiumpvp.armorhud.toggle", InputConstants.KEY_J),
			Map.entry("key.osmiumpvp.inventoryhud.toggle", InputConstants.KEY_V),
			Map.entry("key.osmiumpvp.totems.toggle", InputConstants.KEY_H),
			Map.entry("key.osmiumpvp.potions.toggle", InputConstants.KEY_Y),
			Map.entry("key.osmiumpvp.arrows.toggle", InputConstants.KEY_B),
			Map.entry("key.osmiumpvp.helddurability.toggle", InputConstants.KEY_Z),
			Map.entry("key.osmiumpvp.hitboxes.toggle", InputConstants.KEY_X),
			Map.entry("key.osmiumpvp.macepreview.toggle", InputConstants.KEY_APOSTROPHE),
			Map.entry("key.osmiumpvp.healtiming.toggle", InputConstants.KEY_R),
			Map.entry("key.osmiumpvp.blockhighlight.toggle", InputConstants.KEY_C),
			Map.entry("key.osmiumpvp.fpsping.toggle", InputConstants.KEY_COMMA),
			Map.entry("key.osmiumpvp.coords.toggle", InputConstants.KEY_PERIOD),
			Map.entry("key.osmiumpvp.freelook.look", InputConstants.KEY_LALT),
			Map.entry("key.osmiumpvp.saturation.toggle", InputConstants.KEY_SEMICOLON));

	private TestKeys() {
	}

	static void bind(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			for (KeyMapping key : mc.options.keyMappings) {
				Integer code = KEYS.get(key.getName());
				if (code != null) {
					key.setKey(InputConstants.Type.KEYBOARD.getOrCreate(code));
				}
			}
			KeyMapping.resetMapping();
		});
	}

	/** Back to how a new player has them: nothing bound. */
	static void unbind(ClientGameTestContext context) {
		context.runOnClient(mc -> {
			for (KeyMapping key : mc.options.keyMappings) {
				if (KEYS.containsKey(key.getName())) {
					key.setKey(InputConstants.UNKNOWN);
				}
			}
			KeyMapping.resetMapping();
		});
	}
}
