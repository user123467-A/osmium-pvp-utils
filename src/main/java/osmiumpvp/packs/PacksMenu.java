package osmiumpvp.packs;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;

/** Buttons for the main menu ("osmiumpvp_menu" entrypoint); JDK types only, so no dependency on it. */
public class PacksMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Packs & Tweaks|Open", () -> Minecraft.getInstance().gui.setScreen(Ui.open(Ui.lastTab)));
	}

	/** Commands for the commands list ("osmiumpvp_commands" entrypoint). */
	public static class Commands implements Supplier<Map<String, String>> {
		@Override
		public Map<String, String> get() {
			Map<String, String> m = new LinkedHashMap<>();
			m.put("Packs & Tweaks|/packmixer", "Open the pack mixer");
			m.put("Packs & Tweaks|/tweaks", "Open tweaks");
			return m;
		}
	}
}
