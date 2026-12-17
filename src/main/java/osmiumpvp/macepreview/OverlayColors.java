package osmiumpvp.macepreview;

import osmiumpvp.macepreview.mixin.OverlayTextureAccessor;

import com.mojang.blaze3d.platform.NativeImage;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;

/**
 * The game colors hurt mobs red with a small 16x16 texture, of which it only uses rows 3 (red) and 10 (white flash).
 * This puts Mace Preview's colors in three of the unused rows.
 */
public final class OverlayColors {
	public static final int FULL_LIGHT = 0xF000F0;
	/** The overlay of the entity being drawn right now, 0 if it isn't colored. */
	public static int drawing;

	private static final int FIRST_ROW = 5;
	private static int[] written = {};

	private OverlayColors() {
	}

	static int coords(MacePreview.Verdict verdict) {
		return OverlayTexture.pack(0, FIRST_ROW + verdict.ordinal());
	}

	/** Writes the colors from the settings, if they changed. */
	static void update(Minecraft mc) {
		Settings s = Settings.get();
		// The texture's alpha is how much of the model's own look stays.
		int alpha = Math.round((1 - s.strength.amount) * 255) << 24;
		int[] want = new int[MacePreview.Verdict.values().length];
		for (MacePreview.Verdict verdict : MacePreview.Verdict.values()) {
			want[verdict.ordinal()] = alpha | 0xFFFFFF & switch (verdict) {
				case DIES -> s.dies;
				case SURVIVES -> s.survives;
				case TOTEM -> s.totem;
			};
		}
		if (java.util.Arrays.equals(want, written)) {
			return;
		}
		written = want;
		OverlayTextureAccessor overlay = (OverlayTextureAccessor) mc.gameRenderer.overlayTexture();
		//? if >=26.4 {
		/*// This texture can't be written to later: make it again, which paints the colors too (OverlayTextureMixin).
		var old = overlay.osmiumpvp$view();
		overlay.osmiumpvp$setView(new OverlayTexture().getTextureView());
		old.close();
		*///?} else {
		paint(overlay.osmiumpvp$texture().getPixels());
		overlay.osmiumpvp$texture().upload();
		//?}
	}

	public static void paint(NativeImage image) {
		for (int i = 0; i < written.length; i++) {
			for (int x = 0; x < 16; x++) {
				image.setPixel(x, FIRST_ROW + i, written[i]);
			}
		}
	}
}
