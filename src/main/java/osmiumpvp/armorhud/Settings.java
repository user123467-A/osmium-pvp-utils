package osmiumpvp.armorhud;

import osmiumpvp.common.Hud;
import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Armor HUD settings, saved to config/osmiumpvp-armorhud.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-armorhud.json");

	public enum Layout {
		ROW("Row"), COLUMN("Column");

		public final String label;

		Layout(String label) {
			this.label = label;
		}
	}

	public enum Text {
		LEFT("Number left"), LEFT_MAX("Left / max"), PERCENT("Percent"), NONE("None");

		public final String label;

		Text(String label) {
			this.label = label;
		}
	}

	/** 2 from 1.0.1 on; files from 1.0.0 have none and get the new defaults once. */
	public int version = 2;
	public boolean enabled = true;
	public Layout layout = Layout.ROW;
	public Text text = Text.LEFT;
	public boolean stats = true;
	public boolean held = false;
	public boolean hideEmpty = false;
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
				String text = Files.readString(FILE);
				Settings s = GSON.fromJson(text, Settings.class);
				if (s != null) {
					if (!text.contains("\"version\"")) {
						s.background = false; // 1.0.0 drew a dark box by default
						s.text = Text.LEFT; // durability numbers instead of percent
						s.version = 2;
					}
					if (s.hud == null) {
						s.hud = new Hud.Pos();
					}
					if (s.layout == null) {
						s.layout = Layout.ROW;
					}
					if (s.text == null) {
						s.text = Text.LEFT;
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[armorhud] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[armorhud] could not save " + FILE + ": " + e);
		}
	}
}
