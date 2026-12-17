package osmiumpvp.helddurability;

import osmiumpvp.common.Hud;
import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Held Durability settings, saved to config/osmiumpvp-helddurability.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-helddurability.json");

	public enum Layout {
		COLUMN("Stacked"), ROW("Side by side");

		public final String label;

		Layout(String label) {
			this.label = label;
		}
	}

	public enum Text {
		LEFT("Number left"), LEFT_MAX("Left / max"), PERCENT("Percent");

		public final String label;

		Text(String label) {
			this.label = label;
		}
	}

	public boolean enabled = true;
	public boolean mainHand = true;
	public boolean offhand = true;
	public Text text = Text.LEFT;
	public Layout layout = Layout.COLUMN;
	public boolean icons = true;
	public boolean background = false;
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
				Settings s = GSON.fromJson(Files.readString(FILE), Settings.class);
				if (s != null) {
					if (s.text == null) {
						s.text = Text.LEFT;
					}
					if (s.layout == null) {
						s.layout = Layout.COLUMN;
					}
					if (s.hud == null) {
						s.hud = new Hud.Pos();
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[helddurability] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[helddurability] could not save " + FILE + ": " + e);
		}
	}
}
