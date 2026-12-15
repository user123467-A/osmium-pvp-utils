package osmiumpvp.damagepreview;

import osmiumpvp.platform.Platform;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ToIntFunction;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The crosshair charge % and crit C, and a color for each kind of text: click a swatch to pick it. */
public class ColorsScreen extends Screen {
	/** The 16 chat colors. */
	public static final int[] PALETTE = {0xFFFFFFFF, 0xFFAAAAAA, 0xFF555555, 0xFF000000, 0xFFFF5555, 0xFFAA0000, 0xFFFFAA00, 0xFFFFFF55,
			0xFF55FF55, 0xFF00AA00, 0xFF55FFFF, 0xFF00AAAA, 0xFF5555FF, 0xFF0000AA, 0xFFFF55FF, 0xFFAA00AA};
	private static final int SWATCH = 10;
	private static final int ROW = 14;
	private static final int TOP = 58;
	private static final int LABEL_W = 150;

	/** One color setting: its name, an example of the text, and how to read and write it. */
	public record Entry(String name, String example, ToIntFunction<Settings> get, Setter set) {
	}

	public interface Setter {
		void set(Settings settings, int color);
	}

	public static final List<Entry> ENTRIES = List.of(
			new Entry("Hit", "Hit 6.4  4 hits", st -> st.hitColor, (st, c) -> st.hitColor = c),
			new Entry("Crit", "Crit 9.6  3 hits", st -> st.critColor, (st, c) -> st.critColor = c),
			new Entry("Health", "HP 20.0", st -> st.hpColor, (st, c) -> st.hpColor = c),
			new Entry("Shield warning", "Shield up - hit blocked", st -> st.shieldColor, (st, c) -> st.shieldColor = c),
			new Entry("Swing charge (head)", "Now 3.1 (62% charged)", st -> st.nowColor, (st, c) -> st.nowColor = c),
			new Entry("Crit ready (head)", "Crit ready", st -> st.critReadyColor, (st, c) -> st.critReadyColor = c),
			new Entry("Charge % (crosshair)", "62%", st -> st.chargeColor, (st, c) -> st.chargeColor = c),
			new Entry("Crit C (crosshair)", "C", st -> st.critMarkColor, (st, c) -> st.critMarkColor = c));

	private final Screen parent;
	/** With Osmium Utils installed only the crosshair text is ours, so only its two colors are listed. */
	private final List<Entry> entries = Platform.merged() ? ENTRIES.subList(ENTRIES.size() - 2, ENTRIES.size()) : ENTRIES;

	public ColorsScreen(Screen parent) {
		super(Component.literal(Platform.merged() ? "Crosshair Charge" : "Damage Preview: crosshair & colors"));
		this.parent = parent;
	}

	private int left() {
		return this.width / 2 - (LABEL_W + PALETTE.length * (SWATCH + 2)) / 2;
	}

	@Override
	protected void init() {
		int w = 120;
		int x = this.width / 2 - (w * 3 + 8) / 2;
		cycle(x, 26, w, st -> "Charge %: " + (st.crosshairCharge ? "ON" : "OFF"),
				"Your swing charge, small, under the crosshair while it charges", st -> st.crosshairCharge = !st.crosshairCharge);
		cycle(x + w + 4, 26, w, st -> "Crit C: " + (st.crosshairCrit ? "ON" : "OFF"),
				"A C under the crosshair when a hit right now would be a crit (falling, not sprinting)",
				st -> st.crosshairCrit = !st.crosshairCrit);
		cycle(x + (w + 4) * 2, 26, w, st -> "Size: " + Math.round(st.crosshairScale * 100) + "%", "Size of the text under the crosshair",
				Settings::nextCrosshairScale);
		int y = TOP + entries.size() * ROW + 8;
		addRenderableWidget(Button.builder(Component.literal("Reset colors"), b -> {
			Settings fresh = new Settings();
			for (Entry e : entries) {
				e.set().set(Settings.get(), e.get().applyAsInt(fresh));
			}
			Settings.get().save();
		}).bounds(this.width / 2 - 124, y, 120, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(this.width / 2 + 4, y, 120, 20).build());
	}

	private void cycle(int x, int y, int w, Function<Settings, String> text, String tip, Consumer<Settings> change) {
		addRenderableWidget(Button.builder(Component.literal(text.apply(Settings.get())), b -> {
			change.accept(Settings.get());
			Settings.get().save();
			b.setMessage(Component.literal(text.apply(Settings.get())));
		}).bounds(x, y, w, 20).tooltip(Tooltip.create(Component.literal(tip))).build());
	}

	/** Screen position of a swatch: {x, y}. */
	public int[] swatch(int entry, int color) {
		return new int[] {left() + LABEL_W + color * (SWATCH + 2), TOP + entry * ROW};
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		if (super.mouseClicked(event, doubleClick)) {
			return true;
		}
		for (int i = 0; i < entries.size(); i++) {
			for (int c = 0; c < PALETTE.length; c++) {
				int[] at = swatch(i, c);
				if (event.x() >= at[0] && event.x() < at[0] + SWATCH && event.y() >= at[1] && event.y() < at[1] + SWATCH) {
					entries.get(i).set().set(Settings.get(), PALETTE[c]);
					Settings.get().save();
					return true;
				}
			}
		}
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		g.centeredText(this.font, getTitle().getString(), this.width / 2, 10, 0xFFFFAA00);
		Settings st = Settings.get();
		for (int i = 0; i < entries.size(); i++) {
			Entry e = entries.get(i);
			int color = e.get().applyAsInt(st);
			int y = TOP + i * ROW;
			g.text(this.font, e.example(), left(), y + 1, color, true);
			for (int c = 0; c < PALETTE.length; c++) {
				int[] at = swatch(i, c);
				boolean chosen = PALETTE[c] == color;
				g.fill(at[0] - 1, at[1] - 1, at[0] + SWATCH + 1, at[1] + SWATCH + 1, chosen ? 0xFFFFFFFF : 0xFF303030);
				g.fill(at[0], at[1], at[0] + SWATCH, at[1] + SWATCH, PALETTE[c]);
			}
			if (mouseY >= y && mouseY < y + SWATCH && mouseX >= left() && mouseX < left() + LABEL_W) {
				g.setTooltipForNextFrame(this.font, Component.literal(e.name()), mouseX, mouseY);
			}
		}
	}

	@Override
	public void onClose() {
		Settings.get().save();
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
