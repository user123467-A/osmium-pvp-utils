package osmiumpvp.healtiming;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;

/**
 * The crosshair icons: just the outer pixels of the item's own texture (from the resource packs in use), see-through
 * inside, in gray or the texture's own colors.
 */
final class Icons {
	/** The outline of a texture: {@code argb[y * size + x]}, 0 where nothing is drawn. */
	record Icon(int size, int[] argb) {
	}

	private static final int GRAY = 0xFFC8C8C8;
	/** The notch apple has the golden apple's texture, so it gets a faint purple gray to tell them apart. */
	private static final int NOTCH_GRAY = 0xFFD2B9E6;

	private static final Map<HealTiming.Kind, Icon> CACHE = new EnumMap<>(HealTiming.Kind.class);
	private static String cachedPacks = "";

	private Icons() {
	}

	static Icon of(HealTiming.Kind kind) {
		String packs = Minecraft.getInstance().getResourcePackRepository().getSelectedIds().toString();
		if (!packs.equals(cachedPacks)) {
			CACHE.clear();
			cachedPacks = packs;
		}
		return CACHE.computeIfAbsent(kind, k -> outline(texture(k)));
	}

	private static String texture(HealTiming.Kind kind) {
		return switch (kind) {
			case FOOD -> "cooked_beef";
			case GOLDEN_APPLE -> "golden_apple";
			case NOTCH_APPLE -> "enchanted_golden_apple";
			case POTION -> "splash_potion";
		};
	}

	/** Pixels that are drawn but touch the edge or a see-through pixel on one of their four sides. */
	private static Icon outline(String name) {
		BufferedImage image = read(name);
		if (image == null && name.equals("enchanted_golden_apple")) {
			image = read("golden_apple");
		}
		if (image == null) {
			return new Icon(16, new int[256]);
		}
		int size = Math.min(image.getWidth(), image.getHeight());
		int[] out = new int[size * size];
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) {
				if (solid(image, size, x, y) && !(solid(image, size, x - 1, y) && solid(image, size, x + 1, y)
						&& solid(image, size, x, y - 1) && solid(image, size, x, y + 1))) {
					out[y * size + x] = image.getRGB(x, y) | 0xFF000000;
				}
			}
		}
		return new Icon(size, out);
	}

	private static boolean solid(BufferedImage image, int size, int x, int y) {
		return x >= 0 && y >= 0 && x < size && y < size && (image.getRGB(x, y) >>> 24) > 16;
	}

	private static BufferedImage read(String name) {
		Optional<Resource> res = Minecraft.getInstance().getResourceManager()
				.getResource(Identifier.withDefaultNamespace("textures/item/" + name + ".png"));
		if (res.isEmpty()) {
			return null;
		}
		try (InputStream in = res.get().open()) {
			return ImageIO.read(in);
		} catch (IOException e) {
			System.err.println("[healtiming] could not read the " + name + " texture: " + e);
			return null;
		}
	}

	/** Draws the outline {@code px} GUI pixels wide, top-left at x, y. */
	static void draw(GuiGraphicsExtractor g, HealTiming.Kind kind, Icon icon, float x, float y, float px, boolean colored, float alpha) {
		int gray = kind == HealTiming.Kind.NOTCH_APPLE ? NOTCH_GRAY : GRAY;
		g.pose().pushMatrix();
		g.pose().translate(x, y);
		//? if fabric && <1.21.6 {
		/*// The HUD callback there runs below the chat layer, whose lines would hide the icon: draw it in front (HealTiming hides it under screens).
		com.mojang.blaze3d.vertex.PoseStack front = g.pose();
		front.translate(0, 0, 5000);
		*///?}
		g.pose().scale(px / icon.size(), px / icon.size());
		for (int i = 0; i < icon.argb().length; i++) {
			int color = icon.argb()[i];
			if (color == 0) {
				continue;
			}
			if (!colored) {
				color = gray;
			}
			color = Math.round((color >>> 24) * alpha) << 24 | color & 0xFFFFFF;
			int cx = i % icon.size();
			int cy = i / icon.size();
			g.fill(cx, cy, cx + 1, cy + 1, color);
		}
		g.pose().popMatrix();
	}
}
