package osmiumpvp.armorhud;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class ArmorHudMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Armor HUD|" + (ArmorHud.enabled() ? "ON" : "OFF"), () -> ArmorHud.setEnabled(!ArmorHud.enabled()));
		add.accept(() -> "Armor HUD|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Armor HUD", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Armor HUD: " + onOff(s.enabled), "Turns the armor box on or off", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag the box anywhere and change its size (Reset puts it back by the hotbar)", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new Hud.MoveScreen("Armor HUD", mc.gui.screen(), s.hud, ArmorHud::spot, ArmorHud::preview, s::save));
				}),
				new OptionsScreen.Option(() -> "Layout: " + s.layout.label, "Pieces side by side or stacked",
						() -> s.layout = Settings.Layout.values()[(s.layout.ordinal() + 1) % Settings.Layout.values().length]),
				new OptionsScreen.Option(() -> "Durability: " + s.text.label, "How durability is written under each piece",
						() -> s.text = Settings.Text.values()[(s.text.ordinal() + 1) % Settings.Text.values().length]),
				new OptionsScreen.Option(() -> "Armor stats: " + onOff(s.stats), "Your armor and armor toughness points", () -> s.stats = !s.stats),
				new OptionsScreen.Option(() -> "Held items: " + onOff(s.held), "Also show main hand and offhand", () -> s.held = !s.held),
				new OptionsScreen.Option(() -> "Hide empty slots: " + onOff(s.hideEmpty), "Leave out slots with nothing in them",
						() -> s.hideEmpty = !s.hideEmpty),
				new OptionsScreen.Option(() -> "Background: " + onOff(s.background), "Dark box behind it", () -> s.background = !s.background)),
				s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
