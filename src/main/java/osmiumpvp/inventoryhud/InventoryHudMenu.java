package osmiumpvp.inventoryhud;

import osmiumpvp.common.Hud;
import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint). */
public class InventoryHudMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Inventory HUD|" + (InventoryHud.enabled() ? "ON" : "OFF"), () -> InventoryHud.setEnabled(!InventoryHud.enabled()));
		add.accept(() -> "Inventory HUD|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Inventory HUD", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Inventory HUD: " + onOff(s.enabled), "Your inventory above the hotbar", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Move & resize...", "Drag it anywhere and change its size (Reset puts it back above the hotbar)",
						() -> {
							Minecraft mc = Minecraft.getInstance();
							mc.gui.setScreen(new Hud.MoveScreen("Inventory HUD", mc.gui.screen(), s.hud, InventoryHud::spot,
									InventoryHud::preview, s::save));
						}),
				new OptionsScreen.Option(() -> "Opacity: " + Math.round(s.opacity * 100) + "%", "How see-through it is (click to lower, wraps back to 100%)",
						s::nextOpacity),
				new OptionsScreen.Option(() -> "Hotbar frame: " + onOff(s.frame), "Slots drawn like the hotbar; off shows just the items",
						() -> s.frame = !s.frame),
				new OptionsScreen.Option(() -> "Item counts: " + onOff(s.counts), "Stack counts and durability bars", () -> s.counts = !s.counts),
				new OptionsScreen.Option(() -> "Hide when empty: " + onOff(s.hideEmpty), "Nothing shown while your inventory is empty",
						() -> s.hideEmpty = !s.hideEmpty)), s::save);
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
