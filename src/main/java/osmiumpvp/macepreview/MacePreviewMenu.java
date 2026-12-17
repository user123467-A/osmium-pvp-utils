package osmiumpvp.macepreview;

import osmiumpvp.common.ColorScreen;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class MacePreviewMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Mace Preview|" + (MacePreview.enabled() ? "ON" : "OFF"), () -> MacePreview.setEnabled(!MacePreview.enabled()));
		add.accept(() -> "Mace Preview|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Mace Preview", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Mace Preview: " + (s.enabled ? "ON" : "OFF"),
						"While you hold a mace: would a smash from your height kill the players below?", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "On: " + (s.mobs ? "Players & mobs" : "Players only"), "Who gets colored", () -> s.mobs = !s.mobs),
				new OptionsScreen.Option(() -> "Colors...", "Pick any color for dies, survives and saved by a totem", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new ColorScreen("Mace Preview colors", mc.gui.screen(), List.of(
							new ColorScreen.Entry("Dies", () -> s.dies, c -> s.dies = c, Settings.GREEN),
							new ColorScreen.Entry("Survives", () -> s.survives, c -> s.survives = c, Settings.RED),
							new ColorScreen.Entry("Totem", () -> s.totem, c -> s.totem = c, Settings.YELLOW)), s::save));
				}),
				new OptionsScreen.Option(() -> "Color: " + s.strength.label, "How strongly the color covers them",
						() -> s.strength = Settings.Strength.values()[(s.strength.ordinal() + 1) % Settings.Strength.values().length])),
				s::save);
	}
}
