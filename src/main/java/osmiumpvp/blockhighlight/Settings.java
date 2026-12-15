package osmiumpvp.blockhighlight;

import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Block Highlight settings, saved to config/osmiumpvp-blockhighlight.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	public static final int INFINITE = 0;
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-blockhighlight.json");

	public enum Thickness {
		THIN("Thin", 2f), NORMAL("Normal", 4f), THICK("Thick", 7f);

		public final String label;
		public final float width;

		Thickness(String label, float width) {
			this.label = label;
			this.width = width;
		}
	}

	public boolean enabled = true;
	/** Block id to outline color (ARGB). Nothing is highlighted until you pick some. */
	public Map<String, Integer> blocks = new LinkedHashMap<>();
	/** In blocks, or {@link #INFINITE}: everything the game has loaded. */
	public int range = 16;
	public Thickness thickness = Thickness.NORMAL;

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
					if (s.blocks == null) {
						s.blocks = new LinkedHashMap<>();
					}
					if (s.thickness == null) {
						s.thickness = Thickness.NORMAL;
					}
					s.blocks.values().removeIf(java.util.Objects::isNull);
					if (s.range != INFINITE) {
						s.range = Math.max(8, Math.min(32, s.range));
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[blockhighlight] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[blockhighlight] could not save " + FILE + ": " + e);
		}
	}
}
