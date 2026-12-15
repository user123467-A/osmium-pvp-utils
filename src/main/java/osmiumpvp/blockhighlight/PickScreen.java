package osmiumpvp.blockhighlight;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** A searchable grid of every block: pick a color, then click blocks to outline them in it. Picked blocks come first. */
public class PickScreen extends Screen {
	public static final int[] COLORS = {0xFFFF2020, 0xFFFF8800, 0xFFFFFF00, 0xFF80FF00, 0xFF00FF40, 0xFF00FFFF, 0xFF3080FF, 0xFF9040FF,
			0xFFFF00FF, 0xFFFF80C0, 0xFFFFFFFF};
	private static final int CELL = 20;
	private static final int TOP = 62;
	private static final int SWATCH = 14;

	private record Entry(Block block, ItemStack icon, String name) {
	}

	private final Screen parent;
	private final List<Entry> all = new ArrayList<>();
	private final List<Entry> shown = new ArrayList<>();
	private EditBox search;
	private String query = "";
	private int color = COLORS[5];
	private int scroll;

	public PickScreen(Screen parent) {
		super(Component.literal("Pick blocks to highlight"));
		this.parent = parent;
		for (Block b : BuiltInRegistries.BLOCK) {
			ItemStack icon = b == Blocks.WATER ? new ItemStack(Items.WATER_BUCKET) : b == Blocks.LAVA ? new ItemStack(Items.LAVA_BUCKET)
					: new ItemStack(b.asItem());
			// Blocks without an item of their own (wall torches...) go with the one that has it.
			if (!icon.isEmpty() && BlockHighlight.pickedAs(b) == b) {
				all.add(new Entry(b, icon, b.getName().getString()));
			}
		}
	}

	private int columns() {
		return Math.max(1, (this.width - 20) / CELL);
	}

	private int rows() {
		return Math.max(1, (this.height - TOP - 32) / CELL);
	}

	private int left() {
		return (this.width - columns() * CELL) / 2;
	}

	private int swatchX(int i) {
		return this.width / 2 + 4 + i * (SWATCH + 2);
	}

	@Override
	protected void init() {
		search = new EditBox(this.font, this.width / 2 - 154, 24, 150, 16, Component.literal("Search"));
		search.setHint(Component.literal("Search blocks...").withStyle(s -> s.withColor(0x707070)));
		search.setValue(query);
		search.setResponder(v -> {
			query = v;
			scroll = 0;
			filter();
		});
		addRenderableWidget(search);
		setInitialFocus(search);
		addRenderableWidget(Button.builder(Component.literal("Remove all"), b -> {
			Settings.get().blocks.clear();
			changed();
			filter();
		}).bounds(this.width / 2 - 104, this.height - 26, 100, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(this.width / 2 + 4, this.height - 26, 100, 20).build());
		filter();
	}

	private void filter() {
		String q = query.strip().toLowerCase(Locale.ROOT);
		Map<String, Integer> picked = Settings.get().blocks;
		List<Entry> rest = new ArrayList<>();
		shown.clear();
		for (Entry e : all) {
			String id = BlockHighlight.id(e.block());
			if (e.name().toLowerCase(Locale.ROOT).contains(q) || id.contains(q)) {
				(picked.containsKey(id) ? shown : rest).add(e);
			}
		}
		shown.addAll(rest);
		scroll = Math.clamp(scroll, 0, maxScroll());
	}

	private int maxScroll() {
		return Math.max(0, (shown.size() + columns() - 1) / columns() - rows());
	}

	private static void changed() {
		BlockHighlight.blocksChanged();
		Settings.get().save();
	}

	/** The middle of this block's cell on screen, or null when it's scrolled away or filtered out. */
	public int[] cell(Block block) {
		for (int i = 0; i < columns() * rows() && i + scroll * columns() < shown.size(); i++) {
			if (shown.get(i + scroll * columns()).block() == block) {
				return new int[] {left() + i % columns() * CELL + CELL / 2, TOP + i / columns() * CELL + CELL / 2};
			}
		}
		return null;
	}

	/** The middle of a color on screen. */
	public int[] swatch(int i) {
		return new int[] {swatchX(i) + SWATCH / 2, 25 + SWATCH / 2};
	}

	private Entry at(double mx, double my) {
		int col = (int) Math.floor((mx - left()) / CELL);
		int row = (int) Math.floor((my - TOP) / CELL);
		int i = (row + scroll) * columns() + col;
		return col < 0 || col >= columns() || row < 0 || row >= rows() || i >= shown.size() ? null : shown.get(i);
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		for (int i = 0; i < COLORS.length; i++) {
			if (event.x() >= swatchX(i) && event.x() < swatchX(i) + SWATCH && event.y() >= 25 && event.y() < 25 + SWATCH) {
				color = COLORS[i];
				return true;
			}
		}
		Entry e = at(event.x(), event.y());
		if (e != null) {
			// Same color again removes it; another color recolors it. The order stays until the next search.
			Map<String, Integer> picked = Settings.get().blocks;
			String id = BlockHighlight.id(e.block());
			if (Integer.valueOf(color).equals(picked.get(id))) {
				picked.remove(id);
			} else {
				picked.put(id, color);
			}
			changed();
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double mx, double my, double sx, double sy) {
		scroll = Math.clamp(scroll - (int) Math.signum(sy), 0, maxScroll());
		return true;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		g.centeredText(this.font, getTitle().getString(), this.width / 2, 8, 0xFFFFAA00);
		g.centeredText(this.font, "Pick a color, then click blocks. Click again to remove.", this.width / 2, 47, 0xFFAAAAAA);
		for (int i = 0; i < COLORS.length; i++) {
			int x = swatchX(i);
			g.fill(x - 1, 24, x + SWATCH + 1, 26 + SWATCH, COLORS[i] == color ? 0xFFFFFFFF : 0xFF303030);
			g.fill(x + 1, 26, x + SWATCH - 1, 24 + SWATCH, COLORS[i]);
		}
		Map<String, Integer> picked = Settings.get().blocks;
		Entry over = at(mouseX, mouseY);
		for (int i = 0; i < columns() * rows() && i + scroll * columns() < shown.size(); i++) {
			Entry e = shown.get(i + scroll * columns());
			int x = left() + i % columns() * CELL;
			int y = TOP + i / columns() * CELL;
			Integer c = picked.get(BlockHighlight.id(e.block()));
			g.fill(x, y, x + CELL - 1, y + CELL - 1, e == over ? 0x80FFFFFF : 0x60000000);
			g.item(e.icon(), x + 1, y + 1);
			if (c != null) {
				g.outline(x, y, CELL - 1, CELL - 1, c);
				g.outline(x + 1, y + 1, CELL - 3, CELL - 3, c);
			}
		}
		if (shown.isEmpty()) {
			g.centeredText(this.font, "No blocks found", this.width / 2, TOP + 20, 0xFFAAAAAA);
		}
		if (over != null) {
			g.setTooltipForNextFrame(this.font, Component.literal(over.name()), mouseX, mouseY);
		}
	}

	@Override
	public void onClose() {
		Settings.get().save();
		// The settings screen counts the picked blocks on its button.
		this.minecraft.gui.setScreen(parent);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
