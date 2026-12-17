package osmiumpvp.macepreview.mixin;

//? if <1.21.2 {
/*import osmiumpvp.macepreview.OverlayColors;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/^* Armor in Mace Preview's color too: drawn like a body, since the game's armor shader ignores overlays. ^/
@Mixin(HumanoidArmorLayer.class)
public class TintedOldArmorMixin {
	// NeoForge draws through its own copies of these, which take any Model.
	//? if neoforge {
	/^private static final String MODEL = "renderModel(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;ILnet/minecraft/resources/Identifier;)V";
	private static final String TRIM = "renderTrim(Lnet/minecraft/core/Holder;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/item/armortrim/ArmorTrim;Lnet/minecraft/client/model/Model;Z)V";
	private static final String GLINT = "renderGlint(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/model/Model;)V";
	^///?} else {
	private static final String MODEL = "renderModel";
	private static final String TRIM = "renderTrim";
	private static final String GLINT = "renderGlint";
	//?}

	@WrapOperation(method = MODEL, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/RenderType;"))
	private RenderType osmiumpvp$withOverlay(Identifier texture, Operation<RenderType> original) {
		return OverlayColors.drawing != 0 ? RenderType.entityCutoutNoCull(texture) : original.call(texture);
	}

	@ModifyExpressionValue(method = MODEL, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/texture/OverlayTexture;NO_OVERLAY:I"))
	private int osmiumpvp$useOverlay(int original) {
		return OverlayColors.drawing != 0 ? OverlayColors.drawing : original;
	}

	/^* No glint and no trim while colored: they'd be drawn over the color. ^/
	@Inject(method = {TRIM, GLINT}, at = @At("HEAD"), cancellable = true)
	private void osmiumpvp$colorOnly(CallbackInfo ci) {
		if (OverlayColors.drawing != 0) {
			ci.cancel();
		}
	}
}
*///?}
