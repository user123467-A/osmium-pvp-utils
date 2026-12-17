package osmiumpvp.blockhighlight;

import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class BlockHighlightMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Block Highlight|" + (BlockHighlight.enabled() ? "ON" : "OFF"),
				() -> BlockHighlight.setEnabled(!BlockHighlight.enabled()));
		add.accept(() -> "Block Highlight|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Block Highlight", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Block Highlight: " + (s.enabled ? "ON" : "OFF"), "Turns the outlines on or off",
						() -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Pick blocks... (" + s.blocks.size() + ")", "Choose which blocks are outlined, and in which color", () -> {
					Minecraft mc = Minecraft.getInstance();
					mc.gui.setScreen(new PickScreen(mc.gui.screen()));
				}),
				new OptionsScreen.Option(() -> "Lines: " + s.thickness.label, "How thick the outlines are",
						() -> s.thickness = Settings.Thickness.values()[(s.thickness.ordinal() + 1) % Settings.Thickness.values().length]),
				new OptionsScreen.Option(() -> "Range: " + (s.range == Settings.INFINITE ? "Infinite" : s.range + " blocks"),
						"How far away blocks are outlined. Infinite is as far as your render distance goes.",
						() -> s.range = s.range >= 32 ? Settings.INFINITE : s.range + 8)),
				s::save);
	}
}
