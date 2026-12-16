package osmiumpvp.menu;

import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

/**
 * Installing Osmium Utils next to this mod (or removing it) changes which of the two has the keys for the features
 * both have, and the game forgets binds of keys that are gone. So a bind made for one mod's key moves to the other's.
 */
final class KeyCarryOver {
	/** This mod's key to Osmium Utils' key for the same thing. */
	private static final Map<String, String> SAME = Map.of(
			"key.osmiumpvp.menu.open", "key.myutils.menu",
			"key.osmiumpvp.packs.tweaks", "key.statshud.tweaks",
			"key.osmiumpvp.damagepreview.toggle", "key.damagepreview.toggle",
			"key.osmiumpvp.damagepreview.settings", "key.damagepreview.settings",
			"key.osmiumpvp.tabinfo.toggle", "key.tabinfo.toggle",
			"key.osmiumpvp.tabinfo.screen", "key.tabinfo.screen",
			"key.osmiumpvp.fpsping.toggle", "key.fpsping.toggle",
			"key.osmiumpvp.coords.toggle", "key.coords.toggle",
			"key.osmiumpvp.freelook.look", "key.freelook.look",
			"key.osmiumpvp.saturation.toggle", "key.saturation.toggle");

	private static Map<String, String> saved;

	private KeyCarryOver() {
	}

	static void init() {
		saved = read(Platform.configDir().resolveSibling("options.txt")); // before the game saves it again
		Platform.onTick(mc -> {
			if (saved != null) {
				Map<String, String> binds = saved;
				saved = null;
				apply(mc, binds);
			}
		});
	}

	/** Every key in options.txt that is bound to something: key name to what it's bound to. */
	private static Map<String, String> read(Path options) {
		Map<String, String> out = new HashMap<>();
		if (!Files.exists(options)) {
			return out;
		}
		try {
			for (String line : Files.readAllLines(options)) {
				String[] parts = line.split(":"); // NeoForge adds ":CONTROL" and such
				if (parts.length >= 2 && parts[0].startsWith("key_") && !parts[1].equals("key.keyboard.unknown")) {
					out.put(parts[0].substring("key_".length()), parts[1]);
				}
			}
		} catch (IOException e) {
			System.err.println("[osmiumpvp] could not read " + options + ": " + e);
		}
		return out;
	}

	/** Moves binds of keys that are gone to the other mod's key, unless that one is already bound. */
	static void apply(Minecraft mc, Map<String, String> binds) {
		Map<String, KeyMapping> keys = new HashMap<>();
		for (KeyMapping key : mc.options.keyMappings) {
			keys.put(key.getName(), key);
		}
		boolean changed = false;
		for (var e : SAME.entrySet()) {
			changed |= move(keys, binds, e.getKey(), e.getValue()) | move(keys, binds, e.getValue(), e.getKey());
		}
		if (changed) {
			KeyMapping.resetMapping();
			mc.options.save();
		}
	}

	private static boolean move(Map<String, KeyMapping> keys, Map<String, String> binds, String from, String to) {
		KeyMapping target = keys.get(to);
		if (keys.containsKey(from) || target == null || !target.isUnbound() || !binds.containsKey(from)) {
			return false;
		}
		try {
			target.setKey(InputConstants.getKey(binds.get(from)));
			return true;
		} catch (IllegalArgumentException e) {
			return false; // not a key this version knows
		}
	}
}
