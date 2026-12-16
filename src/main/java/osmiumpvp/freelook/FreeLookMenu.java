package osmiumpvp.freelook;

import osmiumpvp.platform.Platform;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint); JDK types only, so no dependency on it. */
public class FreeLookMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Free Look|" + (FreeLook.enabled() ? "ON" : "OFF"), () -> FreeLook.setEnabled(!FreeLook.enabled()));
		add.accept(() -> "Free Look|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	/** The same buttons in Osmium Utils' menu, for versions of it (before 1.7.0) that have no Free Look themselves. */
	public static class ForOsmiumUtils extends FreeLookMenu {
		@Override
		public void accept(BiConsumer<Supplier<String>, Runnable> add) {
			if (Platform.runsHere("freelook.FreeLook")) {
				super.accept(add);
			}
		}
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Free Look", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Free Look: " + (s.enabled ? "ON" : "OFF"),
						"Look around in third person without turning. Some servers don't allow it: turn it off there", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Key: " + FreeLook.keyName(), "Opens Controls to pick the key (\"Free Look: look around\")", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new KeyBindsScreen(mc.gui.screen(), mc.options));
				}),
				new OptionsScreen.Option(() -> "Mode: " + (s.toggle ? "Toggle" : "Hold"),
						"Hold the key to look around, or press it once to start and again to stop", () -> s.toggle = !s.toggle)),
				s::save);
	}
}
