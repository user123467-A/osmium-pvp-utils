package osmiumpvp.macepreview.mixin;

//? if <1.21.2 {
/*import osmiumpvp.macepreview.OverlayColors;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.layers.ElytraLayer;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* The elytra in Mace Preview's color too. ^/
@Mixin(ElytraLayer.class)
public class TintedOldElytraMixin {
	private static final String DRAW = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V";

	@WrapOperation(method = DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderType;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/RenderType;"))
	private RenderType osmiumpvp$withOverlay(Identifier texture, Operation<RenderType> original) {
		return OverlayColors.drawing != 0 ? RenderType.entityCutoutNoCull(texture) : original.call(texture);
	}

	@ModifyExpressionValue(method = DRAW, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/texture/OverlayTexture;NO_OVERLAY:I"))
	private int osmiumpvp$useOverlay(int original) {
		return OverlayColors.drawing != 0 ? OverlayColors.drawing : original;
	}

	@ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"))
	private boolean osmiumpvp$noGlint(boolean original) {
		return original && OverlayColors.drawing == 0;
	}
}
*///?}
