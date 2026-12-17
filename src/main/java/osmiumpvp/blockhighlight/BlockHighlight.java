package osmiumpvp.blockhighlight;

import osmiumpvp.common.KeyCategory;
import osmiumpvp.platform.Platform;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Block Highlight: a bright outline around every nearby block of the kinds you picked. Never an X-ray: only blocks
 * with an uncovered side count, only the sides facing you are outlined, and anything in front hides the lines.
 */
public class BlockHighlight {
	/** The most blocks outlined at once, nearest first. */
	private static final int MAX = 1500;
	/** With infinite range, blocks this near are still checked all the time; the rest takes a moment longer. */
	private static final int NEAR = 16;
	private static final Direction[] SIDES = Direction.values();

	/** An outlined block: its box, and which sides (bit = Direction ordinal) aren't covered. */
	public record Mark(BlockPos pos, Block block, AABB box, int open, int color) {
	}

	private static List<Mark> marks = List.of();
	private static List<Mark> near = List.of();
	private static List<Mark> far = List.of();
	/** The chunks left in the current infinite-range round ({x, z, distance}), and what it found so far. */
	private static ArrayDeque<int[]> farQueue;
	private static List<Mark> farFound;
	private static ClientLevel farLevel;
	private static Map<Block, Integer> colors;
	private static int ticks;

	public void onInitializeClient() {
		KeyMapping toggle = Platform.key(new KeyMapping("key.osmiumpvp.blockhighlight.toggle", InputConstants.Type.KEYBOARD,
				InputConstants.UNKNOWN.getValue(), KeyCategory.get(), 1));
		Platform.onTick(mc -> {
			while (toggle.consumeClick()) {
				setEnabled(!enabled());
			}
			update(mc);
		});
		Platform.onWorldLines((lines, partial) -> draw(lines));
	}

	public static boolean enabled() {
		return Settings.get().enabled;
	}

	public static void setEnabled(boolean on) {
		Settings.get().enabled = on;
		Settings.get().save();
	}

	/** The blocks outlined right now. */
	public static List<Mark> marks() {
		return marks;
	}

	/** Call after changing {@link Settings#blocks}. */
	public static void blocksChanged() {
		colors = null;
		far = List.of();
		farQueue = null;
	}

	/** What a block is picked as: itself, or the block its item places (a wall torch counts as a torch). */
	public static Block pickedAs(Block block) {
		var item = block.asItem();
		Block main = item == Items.AIR ? block : Block.byItem(item);
		return main.asItem() == Items.AIR ? block : main;
	}

	public static String id(Block block) {
		return BuiltInRegistries.BLOCK.getKey(block).toString();
	}

	private static Map<Block, Integer> colors() {
		if (colors == null) {
			Map<Block, Integer> out = new HashMap<>();
			Map<String, Integer> picked = Settings.get().blocks;
			if (!picked.isEmpty()) {
				for (Block b : BuiltInRegistries.BLOCK) {
					Integer color = picked.get(id(pickedAs(b)));
					if (color != null && !b.defaultBlockState().isAir()) {
						out.put(b, color);
					}
				}
			}
			colors = out;
		}
		return colors;
	}

	private static void update(Minecraft mc) {
		if (!enabled() || mc.player == null || mc.level == null || colors().isEmpty()) {
			marks = List.of();
			near = List.of();
			far = List.of();
			farQueue = null;
			return;
		}
		int range = Settings.get().range;
		boolean infinite = range == Settings.INFINITE;
		BlockPos center = BlockPos.containing(mc.player.getEyePosition());
		// Often enough that a block someone just placed lights up right away.
		boolean changed = false;
		if (++ticks % (infinite || range <= 16 ? 3 : 8) == 0) {
			near = scan(mc.level, center, infinite ? NEAR : range);
			changed = true;
		}
		if (infinite) {
			changed |= scanFar(mc, center);
		} else {
			far = List.of();
			farQueue = null;
		}
		if (changed) {
			List<Mark> all = new ArrayList<>(near);
			for (Mark m : far) {
				if (m.pos().distSqr(center) > NEAR * NEAR) {
					all.add(m);
				}
			}
			if (all.size() > MAX) {
				all.sort(Comparator.comparingDouble(m -> m.pos().distSqr(center)));
				all = new ArrayList<>(all.subList(0, MAX));
			}
			marks = all;
		}
	}

	/**
	 * Infinite range: goes through the loaded chunks from the nearest outwards, a couple of milliseconds per tick so
	 * the game doesn't stutter, then starts over. True when a round has just finished.
	 */
	private static boolean scanFar(Minecraft mc, BlockPos center) {
		if (farQueue == null || farLevel != mc.level) {
			if (farLevel != mc.level) {
				far = List.of();
			}
			farLevel = mc.level;
			farQueue = new ArrayDeque<>();
			farFound = new ArrayList<>();
			int radius = mc.options.getEffectiveRenderDistance() + 1;
			List<int[]> chunks = new ArrayList<>();
			for (int x = -radius; x <= radius; x++) {
				for (int z = -radius; z <= radius; z++) {
					chunks.add(new int[] {(center.getX() >> 4) + x, (center.getZ() >> 4) + z, x * x + z * z});
				}
			}
			chunks.sort(Comparator.comparingInt(c -> c[2]));
			farQueue.addAll(chunks);
		}
		long end = System.nanoTime() + 2_000_000;
		while (!farQueue.isEmpty() && farFound.size() < MAX && System.nanoTime() < end) {
			int[] c = farQueue.poll();
			LevelChunk chunk = mc.level.getChunkSource().getChunkNow(c[0], c[1]);
			if (chunk == null) {
				continue;
			}
			LevelChunkSection[] sections = chunk.getSections();
			for (int i = 0; i < sections.length; i++) {
				int y = sectionY(mc.level, i);
				scanSection(mc.level, sections[i], c[0] << 4, y, c[1] << 4, (c[0] << 4) + 15, y + 15, (c[1] << 4) + 15, null, 0, farFound);
			}
		}
		if (farQueue.isEmpty() || farFound.size() >= MAX) {
			far = farFound;
			farQueue = null;
			return true;
		}
		return false;
	}

	/** Every picked block within range that has an uncovered side. */
	private static List<Mark> scan(ClientLevel level, BlockPos center, int range) {
		List<Mark> out = new ArrayList<>();
		int minX = center.getX() - range;
		int maxX = center.getX() + range;
		int minY = center.getY() - range;
		int maxY = center.getY() + range;
		int minZ = center.getZ() - range;
		int maxZ = center.getZ() + range;
		for (int cx = minX >> 4; cx <= maxX >> 4; cx++) {
			for (int cz = minZ >> 4; cz <= maxZ >> 4; cz++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
				if (chunk == null) {
					continue;
				}
				LevelChunkSection[] sections = chunk.getSections();
				for (int i = 0; i < sections.length; i++) {
					int y = sectionY(level, i);
					scanSection(level, sections[i], Math.max(minX, cx << 4), Math.max(minY, y), Math.max(minZ, cz << 4),
							Math.min(maxX, (cx << 4) + 15), Math.min(maxY, y + 15), Math.min(maxZ, (cz << 4) + 15), center, range, out);
				}
			}
		}
		return out;
	}

	/** The lowest block height in the level's section with this index. */
	private static int sectionY(ClientLevel level, int index) {
		return level.getSectionYFromSectionIndex(index) << 4;
	}

	/** Adds the picked, uncovered blocks of one section within these limits, and within range of the center unless that's null. */
	private static void scanSection(ClientLevel level, LevelChunkSection section, int minX, int minY, int minZ, int maxX, int maxY, int maxZ,
			BlockPos center, int range, List<Mark> out) {
		Map<Block, Integer> wanted = colors();
		if (minY > maxY || section.hasOnlyAir() || !section.maybeHas(state -> wanted.containsKey(state.getBlock()))) {
			return;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = minY; y <= maxY; y++) {
			for (int z = minZ; z <= maxZ; z++) {
				for (int x = minX; x <= maxX; x++) {
					BlockState state = section.getBlockState(x & 15, y & 15, z & 15);
					Integer color = wanted.get(state.getBlock());
					if (color != null && (center == null || center.distSqr(pos.set(x, y, z)) <= range * range)) {
						Mark mark = mark(level, new BlockPos(x, y, z), state, color);
						if (mark != null) {
							out.add(mark);
						}
					}
				}
			}
		}
	}

	/** Null when solid blocks cover it on every side. */
	private static Mark mark(ClientLevel level, BlockPos pos, BlockState state, int color) {
		int covered = 0;
		for (Direction side : SIDES) {
			BlockPos next = pos.relative(side);
			if (solid(level, next, level.getBlockState(next))) {
				covered |= 1 << side.ordinal();
			}
		}
		if (covered == 63) {
			return null;
		}
		AABB box;
		VoxelShape shape = state.getShape(level, pos);
		if (!shape.isEmpty()) {
			box = shape.bounds();
		} else if (!state.getFluidState().isEmpty()) {
			box = new AABB(0, 0, 0, 1, state.getFluidState().getHeight(level, pos), 1);
		} else {
			box = new AABB(0, 0, 0, 1, 1, 1);
		}
		// A side that doesn't reach the edge of its block (a chest's, say) isn't covered by the neighbor.
		int open = ~covered & 63;
		if (box.minY > 0) {
			open |= 1 << Direction.DOWN.ordinal();
		}
		if (box.maxY < 1) {
			open |= 1 << Direction.UP.ordinal();
		}
		if (box.minZ > 0) {
			open |= 1 << Direction.NORTH.ordinal();
		}
		if (box.maxZ < 1) {
			open |= 1 << Direction.SOUTH.ordinal();
		}
		if (box.minX > 0) {
			open |= 1 << Direction.WEST.ordinal();
		}
		if (box.maxX < 1) {
			open |= 1 << Direction.EAST.ordinal();
		}
		// A hair bigger than the block, so vanilla's black outline on the block you look at doesn't cover it.
		return new Mark(pos, state.getBlock(), box.move(pos.getX(), pos.getY(), pos.getZ()).inflate(0.004), open, color);
	}

	private static boolean solid(ClientLevel level, BlockPos pos, BlockState state) {
		//? if >=1.21.2 {
		return state.isSolidRender();
		//?} else {
		/*return state.isSolidRender(level, pos);
		*///?}
	}

	private static void draw(Platform.Lines lines) {
		Minecraft mc = Minecraft.getInstance();
		if (!enabled() || marks.isEmpty() || mc.level == null || mc.gui.hud.isHidden()) {
			return;
		}
		Vec3 eye = mc.gameRenderer.mainCamera().position();
		float width = Settings.get().thickness.width;
		for (Mark m : marks) {
			// Broken since the last scan.
			if (mc.level.getBlockState(m.pos()).getBlock() != m.block()) {
				continue;
			}
			int sides = m.open() & facing(m.box(), eye);
			if (sides != 0) {
				outline(lines, m.box(), sides, m.color(), width);
			}
		}
	}

	/** The sides of the box you can see from here (all of them from inside it). */
	private static int facing(AABB b, Vec3 eye) {
		int out = 0;
		out |= eye.y < b.minY ? 1 << Direction.DOWN.ordinal() : 0;
		out |= eye.y > b.maxY ? 1 << Direction.UP.ordinal() : 0;
		out |= eye.z < b.minZ ? 1 << Direction.NORTH.ordinal() : 0;
		out |= eye.z > b.maxZ ? 1 << Direction.SOUTH.ordinal() : 0;
		out |= eye.x < b.minX ? 1 << Direction.WEST.ordinal() : 0;
		out |= eye.x > b.maxX ? 1 << Direction.EAST.ordinal() : 0;
		return out == 0 ? 63 : out;
	}

	/** Every edge that belongs to one of these sides, once. */
	private static void outline(Platform.Lines lines, AABB b, int sides, int color, float width) {
		// Corners are numbered by bits: 1 = max x, 2 = max y, 4 = max z.
		for (int i = 0; i < 8; i++) {
			for (int bit = 1; bit < 8; bit <<= 1) {
				if ((i & bit) != 0) {
					continue;
				}
				int touching = 0;
				if (bit != 1) {
					touching |= 1 << ((i & 1) == 0 ? Direction.WEST : Direction.EAST).ordinal();
				}
				if (bit != 2) {
					touching |= 1 << ((i & 2) == 0 ? Direction.DOWN : Direction.UP).ordinal();
				}
				if (bit != 4) {
					touching |= 1 << ((i & 4) == 0 ? Direction.NORTH : Direction.SOUTH).ordinal();
				}
				if ((touching & sides) != 0) {
					lines.line(corner(b, i), corner(b, i | bit), color, width);
				}
			}
		}
	}

	private static Vec3 corner(AABB b, int i) {
		return new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ);
	}
}
