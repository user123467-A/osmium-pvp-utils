package osmiumpvp.totems;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class TotemsMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Totem Counter|" + (Totems.enabled() ? "ON" : "OFF"), () -> Totems.setEnabled(!Totems.enabled()));
		add.accept(() -> "Totem Counter|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Totem Counter", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Totem counter: " + onOff(s.enabled), "Turns all of it on or off", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag the box anywhere and change its size", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new Hud.MoveScreen("Totem Counter", mc.gui.screen(), s.hud, Totems::spot, Totems::preview, s::save));
				}),
				new OptionsScreen.Option(() -> "Your totems: " + onOff(s.own), "How many totems you have left", () -> s.own = !s.own),
				new OptionsScreen.Option(() -> "Pop list: " + onOff(s.list), "Players who popped and how many times", () -> s.list = !s.list),
				new OptionsScreen.Option(() -> "Above their head: " + onOff(s.aboveHead), "\"Popped 3 totems\" over each player",
						() -> s.aboveHead = !s.aboveHead),
				new OptionsScreen.Option(() -> "Chat message: " + onOff(s.chat), "A chat line (only you see it) on every pop", () -> s.chat = !s.chat),
				new OptionsScreen.Option(() -> "Reset on death: " + onOff(s.resetOnDeath), "Start a player's count over when they die",
						() -> s.resetOnDeath = !s.resetOnDeath),
				new OptionsScreen.Option(() -> "Background: " + onOff(s.background), "Dark box behind it", () -> s.background = !s.background),
				new OptionsScreen.Option(() -> "Clear counts", "Forget every pop counted so far", Totems::clear)), s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
