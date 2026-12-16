package osmiumpvp.saturation.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;

import osmiumpvp.saturation.Saturation;

/** Draws saturation on the hunger bar once the game has drawn it, wherever that is (mounts and other mods can move it). */
@Mixin(Hud.class)
public class HudFoodMixin {
	//? if >=26.1 {
	@Unique private static final String osmiumpvp$FOOD = "extractFood";
	//?} else {
	/*@Unique private static final String osmiumpvp$FOOD = "renderFood";
	*///?}

	@Inject(method = osmiumpvp$FOOD, at = @At("RETURN"))
	private void osmiumpvp$draw(GuiGraphicsExtractor g, Player player, int y, int right, CallbackInfo info) {
		Saturation.drawOnHungerBar(g, player, y, right);
	}
}
