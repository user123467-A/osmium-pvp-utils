package osmiumpvp.healtiming;

import osmiumpvp.common.OptionsScreen;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/** Buttons for the main menu ("osmiumpvp_menu" / "myutils_menu" entrypoints). */
public class HealTimingMenu implements Consumer<BiConsumer<Supplier<String>, Runnable>> {
	private static final float[] SCALES = {0.5f, 0.75f, 1f, 1.5f, 2f};

	@Override
	public void accept(BiConsumer<Supplier<String>, Runnable> add) {
		add.accept(() -> "Heal Timing|" + (HealTiming.enabled() ? "ON" : "OFF"), () -> HealTiming.setEnabled(!HealTiming.enabled()));
		add.accept(() -> "Heal Timing|Settings", () -> {
			Minecraft mc = Minecraft.getInstance();
			mc.gui.setScreen(settings(mc.gui.screen()));
		});
	}

	public static Screen settings(Screen parent) {
		Settings s = Settings.get();
		return new OptionsScreen("Heal Timing", parent, () -> List.of(
				new OptionsScreen.Option(() -> "Heal Timing: " + onOff(s.enabled), "Shows an icon by the crosshair when it's a good moment to heal", () -> s.enabled = !s.enabled),
				new OptionsScreen.Option(() -> "Food: " + onOff(s.food), "Steak icon: eat when healing stopped, or when the bar has room for the whole item", () -> s.food = !s.food),
				new OptionsScreen.Option(() -> "Golden apple: " + onOff(s.goldenApple), "In a fight, once its absorption is gone and you've lost 2 hearts", () -> s.goldenApple = !s.goldenApple),
				new OptionsScreen.Option(() -> "Notch apple: " + onOff(s.notchApple), "Only when you're about to die", () -> s.notchApple = !s.notchApple),
				new OptionsScreen.Option(() -> "Healing potion: " + onOff(s.potion), "In a fight, once it heals fully, or right away when you're about to die", () -> s.potion = !s.potion),
				new OptionsScreen.Option(() -> "Inventory items: " + onOff(s.inventory), "Also suggest items not in your hotbar (faded icon, a bit earlier)", () -> s.inventory = !s.inventory),
				new OptionsScreen.Option(() -> "Danger at: " + s.dangerHealth / 2f + " hearts", "In a fight, at this health or less it counts as about to die",
						() -> s.dangerHealth = s.dangerHealth >= 14 ? 4 : s.dangerHealth + 2),
				new OptionsScreen.Option(() -> "Warn early: " + (s.warnEarly <= 0 ? "OFF" : s.warnEarly + " s"),
						"The icon blinks this long before it's time, so you can switch to the item and start eating",
						() -> s.warnEarly = s.warnEarly >= 2 ? 0 : s.warnEarly + 0.5f),
				new OptionsScreen.Option(() -> "Side: " + s.side.label, "Where the icon goes next to the crosshair",
						() -> s.side = Settings.Side.values()[(s.side.ordinal() + 1) % Settings.Side.values().length]),
				new OptionsScreen.Option(() -> "Size: " + Math.round(s.scale * 100) + "%", "Icon size", () -> s.scale = next(s.scale)),
				new OptionsScreen.Option(() -> "Colors: " + (s.textureColors ? "Item colors" : "Gray"), "Gray outline, or the colors of the item's own texture", () -> s.textureColors = !s.textureColors)),
				s::save);
	}

	private static float next(float scale) {
		for (float f : SCALES) {
			if (f > scale + 0.01f) {
				return f;
			}
		}
		return SCALES[0];
	}

	private static String onOff(boolean on) {
		return on ? "ON" : "OFF";
	}
}
