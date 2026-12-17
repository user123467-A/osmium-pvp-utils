package osmiumpvp.hitboxes;

import osmiumpvp.common.ColorScreen;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class HitboxesMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Hitboxes|" + (Hitboxes.enabled() ? "ON" : "OFF"), () -> Hitboxes.setEnabled(!Hitboxes.enabled()));
		add.accept(() -> "Hitboxes|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Hitboxes", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Hitboxes: " + (s.enabled ? "ON" : "OFF"),
						"Boxes that change color while you can hit what's inside", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "On: " + s.targets.label, "What gets a box",
						() -> s.targets = Settings.Targets.values()[(s.targets.ordinal() + 1) % Settings.Targets.values().length]),
				new OptionsScreen.Option(() -> "Colors...", "Pick any color for the boxes, and for when you can hit", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new ColorScreen("Hitbox colors", mc.gui.screen(), List.of(
							new ColorScreen.Entry("Normal", () -> s.color, c -> s.color = c, Hitboxes.WHITE),
							new ColorScreen.Entry("Can hit", () -> s.hitColor, c -> s.hitColor = c, Hitboxes.RED)), s::save));
				}),
				new OptionsScreen.Option(() -> "Lines: " + s.thickness.label, "How thick the lines are",
						() -> s.thickness = Settings.Thickness.values()[(s.thickness.ordinal() + 1) % Settings.Thickness.values().length])),
				s::save);
	}
}
