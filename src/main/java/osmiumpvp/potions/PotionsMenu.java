package osmiumpvp.potions;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class PotionsMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Potion Counter|" + (Potions.enabled() ? "ON" : "OFF"), () -> Potions.setEnabled(!Potions.enabled()));
		add.accept(() -> "Potion Counter|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Potion Counter", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Potion counter: " + onOff(s.enabled), "Turns the box on or off", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag the box anywhere and change its size", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new Hud.MoveScreen("Potion Counter", mc.gui.screen(), s.hud, Potions::spot, Potions::preview, s::save));
				}),
				new OptionsScreen.Option(() -> "Drinkable: " + onOff(s.drink), "Count normal potions", () -> s.drink = !s.drink),
				new OptionsScreen.Option(() -> "Splash: " + onOff(s.splash), "Count splash potions", () -> s.splash = !s.splash),
				new OptionsScreen.Option(() -> "Lingering: " + onOff(s.lingering), "Count lingering potions", () -> s.lingering = !s.lingering),
				new OptionsScreen.Option(() -> "Layout: " + (s.list ? "List" : "Row"), "One per line, or icons side by side", () -> s.list = !s.list),
				new OptionsScreen.Option(() -> "Names: " + onOff(s.names), "Potion names in the list layout", () -> s.names = !s.names),
				new OptionsScreen.Option(() -> "Background: " + onOff(s.background), "Dark box behind it", () -> s.background = !s.background)),
				s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
