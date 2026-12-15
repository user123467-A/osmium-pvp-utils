package osmiumpvp.menu;

import osmiumpvp.platform.Platform;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;

/**
 * Osmium PvP Utils main menu: one key (M, or /osmiumpvp) opens a screen with a button for every
 * feature's menus and toggles.
 *
 * Standalone: features are found through the "osmiumpvp_menu" entrypoint, whose classes
 * implement plain {@code Consumer<BiConsumer<Supplier<String>, Runnable>>} (JDK types only).
 * So no feature imports this package and this package imports no feature: either side can
 * be moved into its own mod. See {@link MenuScreen} for the label format.
 */
public class MyUtils {
	public static final String ID = "osmiumpvp";
	private static boolean openMenu;

	public void onInitializeClient() {
		KeyCarryOver.init();
		if (Platform.merged()) {
			// Osmium Utils is installed: its menu (key or /osmium) has this mod's buttons too, so there is
			// no second menu key, and /osmiumpvp opens that menu.
			Platform.onTick(mc -> {
				if (openMenu && mc.player != null && mc.gui.screen() == null) {
					openMenu = false;
					try {
						mc.gui.setScreen((net.minecraft.client.gui.screens.Screen) Class.forName("myutils.MenuScreen")
								.getDeclaredConstructor().newInstance());
					} catch (ReflectiveOperationException | LinkageError e) {
						mc.gui.setScreen(new MenuScreen());
					}
				}
			});
			Platform.command(ID, () -> openMenu = true);
			return;
		}
		KeyMapping.Category category = KeyCategory.get();
		KeyMapping menuKey = Platform.key(
				new KeyMapping("key.osmiumpvp.menu.open", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), category, 0));

		Platform.onTick(mc -> {
			while (menuKey.consumeClick()) {
				openMenu = true;
			}
			// The chat box is still closing when the command runs, so open on the tick after.
			if (openMenu && mc.player != null && mc.gui.screen() == null) {
				openMenu = false;
				mc.gui.setScreen(new MenuScreen());
			}
		});

		Platform.command(ID, () -> openMenu = true);
	}
}
