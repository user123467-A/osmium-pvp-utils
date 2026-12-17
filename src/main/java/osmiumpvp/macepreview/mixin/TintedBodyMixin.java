package osmiumpvp.macepreview.mixin;

import osmiumpvp.macepreview.MacePreview;
import osmiumpvp.macepreview.OverlayColors;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=1.21.2 {
import osmiumpvp.macepreview.Tinted;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
//?}
//? if <1.21.9 {
/*import org.spongepowered.asm.mixin.injection.ModifyVariable;
*///?}

/** Draws the body in Mace Preview's color, at full brightness, and tells the armor mixins about it. */
@Mixin(LivingEntityRenderer.class)
public class TintedBodyMixin {
	//? if >=1.21.9 {
	private static final String DRAW = "submit";
	//?} else if >=1.21.2 {
	/*private static final String DRAW = "render(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
	*///?} else {
	/*private static final String DRAW = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V";
	*///?}

	//? if >=1.21.2 {
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
			at = @At("TAIL"))
	private void osmiumpvp$pickOverlay(CallbackInfo ci, @Local(argsOnly = true) LivingEntity entity, @Local(argsOnly = true) LivingEntityRenderState state) {
		int overlay = MacePreview.overlay(entity);
		((Tinted) state).osmiumpvp$setOverlay(overlay);
		//? if >=1.21.9 {
		if (overlay != 0) {
			state.lightCoords = OverlayColors.FULL_LIGHT;
		}
		//?}
	}

	@Inject(method = DRAW, at = @At("HEAD"))
	private void osmiumpvp$start(CallbackInfo ci, @Local(argsOnly = true) LivingEntityRenderState state) {
		OverlayColors.drawing = ((Tinted) state).osmiumpvp$overlay();
	}
	//?} else {
	/*@Inject(method = DRAW, at = @At("HEAD"))
	private void osmiumpvp$start(CallbackInfo ci, @Local(argsOnly = true) LivingEntity entity) {
		OverlayColors.drawing = MacePreview.overlay(entity);
	}
	*///?}

	//? if <1.21.9 {
	/*@ModifyVariable(method = DRAW, at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0), argsOnly = true)
	private int osmiumpvp$fullLight(int light) {
		return OverlayColors.drawing != 0 ? OverlayColors.FULL_LIGHT : light;
	}
	*///?}

	@Inject(method = DRAW, at = @At("RETURN"))
	private void osmiumpvp$end(CallbackInfo ci) {
		OverlayColors.drawing = 0;
	}

	@ModifyReturnValue(method = "getOverlayCoords", at = @At("RETURN"))
	private static int osmiumpvp$useOverlay(int original) {
		return OverlayColors.drawing != 0 ? OverlayColors.drawing : original;
	}
}
