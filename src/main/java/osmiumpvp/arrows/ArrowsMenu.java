package osmiumpvp.arrows;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class ArrowsMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Arrow Counter|" + (Arrows.enabled() ? "ON" : "OFF"), () -> Arrows.setEnabled(!Arrows.enabled()));
		add.accept(() -> "Arrow Counter|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Arrow Counter", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Arrow counter: " + onOff(s.enabled), "Turns the counter on or off", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag it anywhere and change its size", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new Hud.MoveScreen("Arrow Counter", mc.gui.screen(), s.hud, Arrows::spot, Arrows::preview, s::save));
				}),
				new OptionsScreen.Option(() -> "Only with bow: " + onOff(s.onlyWithBow), "Show only while holding a bow or crossbow",
						() -> s.onlyWithBow = !s.onlyWithBow),
				new OptionsScreen.Option(() -> "Each kind: " + onOff(s.split), "Spectral and tipped arrows counted apart (the next one fired is highlighted)",
						() -> s.split = !s.split),
				new OptionsScreen.Option(() -> "Layout: " + (s.list ? "List" : "Row"), "One per line, or icons side by side", () -> s.list = !s.list),
				new OptionsScreen.Option(() -> "Names: " + onOff(s.names), "Arrow names in the list layout", () -> s.names = !s.names),
				new OptionsScreen.Option(() -> "Background: " + onOff(s.background), "Dark box behind it", () -> s.background = !s.background)),
				s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
