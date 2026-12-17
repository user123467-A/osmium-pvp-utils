package osmiumpvp.helddurability;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class HeldDurabilityMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Held Durability|" + (HeldDurability.enabled() ? "ON" : "OFF"),
				() -> HeldDurability.setEnabled(!HeldDurability.enabled()));
		add.accept(() -> "Held Durability|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Held Durability", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Held Durability: " + onOff(s.enabled), "Turns the box on or off", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag the box anywhere and change its size (Reset puts it back by the hotbar)", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new Hud.MoveScreen("Held Durability", mc.gui.screen(), s.hud, HeldDurability::spot, HeldDurability::preview, s::save));
				}),
				new OptionsScreen.Option(() -> "Main hand: " + onOff(s.mainHand), "Show the item in your main hand", () -> s.mainHand = !s.mainHand),
				new OptionsScreen.Option(() -> "Offhand: " + onOff(s.offhand), "Show the item in your offhand", () -> s.offhand = !s.offhand),
				new OptionsScreen.Option(() -> "Number: " + s.text.label, "How the durability is written",
						() -> s.text = Settings.Text.values()[(s.text.ordinal() + 1) % Settings.Text.values().length]),
				new OptionsScreen.Option(() -> "Layout: " + s.layout.label, "Items stacked or side by side",
						() -> s.layout = Settings.Layout.values()[(s.layout.ordinal() + 1) % Settings.Layout.values().length]),
				new OptionsScreen.Option(() -> "Item icons: " + onOff(s.icons), "Draw the item next to its number", () -> s.icons = !s.icons),
				new OptionsScreen.Option(() -> "Background: " + onOff(s.background), "Dark box behind it", () -> s.background = !s.background)),
				s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
