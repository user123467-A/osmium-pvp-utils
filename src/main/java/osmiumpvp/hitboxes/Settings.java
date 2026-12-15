package osmiumpvp.hitboxes;

import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Hitbox settings, saved to config/osmiumpvp-hitboxes.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-hitboxes.json");

	public enum Targets {
		HITTABLE("Anything you can hit"), LIVING("Players & mobs"), PLAYERS("Players only");

		public final String label;

		Targets(String label) {
			this.label = label;
		}
	}

	public enum Thickness {
		THIN("Thin", 1.5f), NORMAL("Normal", 2.5f), THICK("Thick", 5f);

		public final String label;
		public final float width;

		Thickness(String label, float width) {
			this.label = label;
			this.width = width;
		}
	}

	public boolean enabled = false;
	public Targets targets = Targets.HITTABLE;
	public Thickness thickness = Thickness.NORMAL;
	public int color = Hitboxes.WHITE;
	/** The color while you can hit what's inside. */
	public int hitColor = Hitboxes.RED;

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
				Settings s = GSON.fromJson(Files.readString(FILE), Settings.class);
				if (s != null) {
					if (s.targets == null) {
						s.targets = Targets.HITTABLE;
					}
					if (s.thickness == null) {
						s.thickness = Thickness.NORMAL;
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[hitboxes] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[hitboxes] could not save " + FILE + ": " + e);
		}
	}
}
