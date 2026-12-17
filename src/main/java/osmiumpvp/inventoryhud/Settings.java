package osmiumpvp.inventoryhud;

import osmiumpvp.common.Hud;
import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Inventory HUD settings, saved to config/osmiumpvp-inventoryhud.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-inventoryhud.json");

	/** 2 from 1.0.1 on; files from 1.0.0 have none and get the new defaults once. */
	public int version = 2;
	/** Off until you turn it on. */
	public boolean enabled = false;
	/** How solid it is, 0.1 (almost see-through) to 1. */
	public float opacity = 1f;
	/** Draw the vanilla hotbar frame behind the slots, so it looks like more hotbar rows. */
	public boolean frame = true;
	public boolean counts = true;
	public boolean hideEmpty = false;
	public Hud.Pos hud = new Hud.Pos();

	private static Settings current = load();

	public static Settings get() {
		return current;
	}

	/** Replaces the settings in memory, for tests. */
	public static void set(Settings settings) {
		current = settings;
	}

	private static Settings load() {
		if (Files.exists(FILE)) {
			try {
				String text = Files.readString(FILE);
				Settings s = GSON.fromJson(text, Settings.class);
				if (s != null) {
					if (!text.contains("\"opacity\"")) {
						s.enabled = false; // before 1.0.4 it started on
					}
					s.opacity = Math.max(0.1f, Math.min(1f, s.opacity));
					if (s.hud == null) {
						s.hud = new Hud.Pos();
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[inventoryhud] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	/** 100% -> 90% -> ... -> 10% -> back to 100%. */
	public void nextOpacity() {
		int pct = Math.round(opacity * 10) - 1;
		opacity = pct < 1 ? 1f : pct / 10f;
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[inventoryhud] could not save " + FILE + ": " + e);
		}
	}
}
