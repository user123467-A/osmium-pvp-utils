package osmiumpvp.potiontimer;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class PotionTimerMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Potion Timers|" + (PotionTimer.enabled() ? "ON" : "OFF"), () -> PotionTimer.setEnabled(!PotionTimer.enabled()));
		add.accept(() -> "Potion Timers|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Potion Timers", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Potion timers: " + onOff(s.enabled), "Turns the timer box on or off", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag the box anywhere and change its size", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new Hud.MoveScreen("Potion Timers", mc.gui.screen(), s.hud, PotionTimer::spot, PotionTimer::preview, s::save));
				}),
				new OptionsScreen.Option(() -> "Icons: " + onOff(s.icons), "Effect icon in front of each row", () -> s.icons = !s.icons),
				new OptionsScreen.Option(() -> "Names: " + onOff(s.names), "Effect name and level", () -> s.names = !s.names),
				new OptionsScreen.Option(() -> "Background: " + onOff(s.background), "Dark box behind the text", () -> s.background = !s.background),
				new OptionsScreen.Option(() -> "Sort: " + s.sort.label, "Order of the rows",
						() -> s.sort = Settings.Sort.values()[(s.sort.ordinal() + 1) % Settings.Sort.values().length]),
				new OptionsScreen.Option(() -> "Blink when ending: " + onOff(s.blink), "Time blinks red in the last 10 seconds",
						() -> s.blink = !s.blink),
				new OptionsScreen.Option(() -> "Hide vanilla icons: " + onOff(s.hideVanilla), "Hides the effect icons in the top-right corner",
						() -> s.hideVanilla = !s.hideVanilla)), s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
