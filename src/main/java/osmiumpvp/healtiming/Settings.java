package osmiumpvp.healtiming;

import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Heal Timing settings, saved to config/osmiumpvp-healtiming.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-healtiming.json");

	public enum Side {
		RIGHT("Right"), LEFT("Left"), BELOW("Below");

		public final String label;

		Side(String label) {
			this.label = label;
		}
	}

	public boolean enabled = true;
	public boolean food = true;
	public boolean goldenApple = true;
	public boolean notchApple = true;
	public boolean potion = true;
	/** Also suggest items that are only in the inventory (drawn half see-through: swap them to the hotbar first). */
	public boolean inventory = true;
	/** Health (not counting absorption) at or below which a fight counts as dangerous. */
	public int dangerHealth = 8;
	/** Seconds ahead to warn (the icon blinks until it's time), 0 for no early warning. */
	public float warnEarly = 1f;
	public Side side = Side.RIGHT;
	public float scale = 1f;
	/** The texture's own colors, or gray. */
	public boolean textureColors = false;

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
					if (s.side == null) {
						s.side = Side.RIGHT;
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[healtiming] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[healtiming] could not save " + FILE + ": " + e);
		}
	}
}
