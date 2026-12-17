package osmiumpvp.arrows;

import osmiumpvp.common.Hud;
import osmiumpvp.platform.Platform;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

/** Arrow counter settings, saved to config/osmiumpvp-arrows.json. */
public final class Settings {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Path FILE = Platform.configDir().resolve("osmiumpvp-arrows.json");

	/** 2 from 1.0.1 on; files from 1.0.0 have none and get the new defaults once. */
	public int version = 2;
	public boolean enabled = true;
	public boolean onlyWithBow = true;
	public boolean split = true;
	public boolean list = false;
	public boolean names = false;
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
						s.version = 2;
					}
					if (s.hud == null) {
						s.hud = new Hud.Pos();
					}
					return s;
				}
			} catch (IOException | RuntimeException e) {
				System.err.println("[arrows] could not read " + FILE + ": " + e);
			}
		}
		return new Settings();
	}

	public void save() {
		try {
			Files.createDirectories(FILE.getParent());
			Files.writeString(FILE, GSON.toJson(this));
		} catch (IOException e) {
			System.err.println("[arrows] could not save " + FILE + ": " + e);
		}
	}
}
