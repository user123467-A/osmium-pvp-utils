package osmiumpvp.macepreview;

import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Mace Preview settings, saved to config/osmiumpvp-macepreview.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-macepreview.json");

	public static final int GREEN = 0xFF20FF20;
	public static final int RED = 0xFFFF2020;
	public static final int YELLOW = 0xFFFFE020;

	public enum Strength {
		LIGHT("Light", 0.4f), NORMAL("Normal", 0.6f), STRONG("Strong", 0.8f);

		public final String label;
		/** How much of the model's own look the color covers. */
		public final float amount;

		Strength(String label, float amount) {
			this.label = label;
			this.amount = amount;
		}
	}

	public boolean enabled = false;
	public boolean mobs = false;
	public Strength strength = Strength.NORMAL;
	public int dies = GREEN;
	public int survives = RED;
	public int totem = YELLOW;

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
					if (s.strength == null) {
						s.strength = Strength.NORMAL;
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[macepreview] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[macepreview] could not save " + FILE + ": " + e);
		}
	}
}
