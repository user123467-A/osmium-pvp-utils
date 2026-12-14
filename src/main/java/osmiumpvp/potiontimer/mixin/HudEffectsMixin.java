package osmiumpvp.potiontimer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.Hud;

import osmiumpvp.potiontimer.PotionTimer;

/** Hides the vanilla effect icons in the top-right corner when the potion timer replaces them. */
@Mixin(Hud.class)
public class HudEffectsMixin {
	@Inject(method = "extractEffects", at = @At("HEAD"), cancellable = true)
	private void osmiumpvp$hideEffects(CallbackInfo ci) {
		if (PotionTimer.hideVanilla()) {
			ci.cancel();
		}
	}
}
