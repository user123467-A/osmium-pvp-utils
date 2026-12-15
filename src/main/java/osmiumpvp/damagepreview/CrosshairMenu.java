package osmiumpvp.damagepreview;

import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;

/**
 * Buttons for Osmium Utils' menu ("myutils_menu" entrypoint). With it installed, its Damage Preview is the one that
 * runs, but that one has no crosshair text, so the charge % and crit C stay here under their own heading.
 */
public class CrosshairMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Crosshair Charge|" + (Settings.get().enabled ? "ON" : "OFF"), () -> {
			Settings st = Settings.get();
			st.enabled = !st.enabled;
			st.save();
		});
		add.accept(() -> "Crosshair Charge|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(new ColorsScreen(mc.gui.screen()));
		});
	}
}
