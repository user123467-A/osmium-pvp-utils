package osmiumpvp.packs;

import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;

/** Packs & Tweaks: K (or /packmixer, /tweaks) opens the pack mixer / tweaks / texture editor window. */
public class Packs {
	private static boolean open;
	private static Ui.Tab openTab = Ui.Tab.TWEAKS;

	public void onInitializeClient() {
		KeyMapping.Category category = KeyCategory.get();
		KeyMapping key = Platform.key(
				new KeyMapping("key.osmiumpvp.packs.tweaks", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category, 1));

		Platform.onTick(mc -> {
			while (key.consumeClick()) {
				if (mc.player != null && mc.gui.screen() == null) {
					mc.gui.setScreen(Ui.open(Ui.lastTab));
				}
			}
			// The chat box is still closing when the command runs, so open on the next tick.
			if (open && mc.gui.screen() == null && mc.player != null) {
				open = false;
				mc.gui.setScreen(Ui.open(openTab));
			}
		});

		Platform.command("tweaks", () -> {
			openTab = Ui.Tab.TWEAKS;
			open = true;
		});
		Platform.command("packmixer", () -> {
			openTab = Ui.Tab.PVP;
			open = true;
		});
	}
}
