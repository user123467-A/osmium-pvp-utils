package osmiumpvp.macepreview.mixin;

//? if >=1.21.2 {

import osmiumpvp.macepreview.OverlayColors;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Armor and elytra in Mace Preview's color too: drawn like a body, since the game's armor shader ignores overlays. */
@Mixin(EquipmentLayerRenderer.class)
public class TintedArmorMixin {
	//? if >=26.4 {
	/*private static final String DRAW = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)I";
	*///?} else if >=1.21.9 {
	private static final String DRAW = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V";
	//?} else if >=1.21.4 {
	/*private static final String DRAW = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/resources/Identifier;)V";
	*///?} else {
	/*private static final String DRAW = "renderLayers(Lnet/minecraft/world/item/equipment/EquipmentModel$LayerType;Lnet/minecraft/resources/Identifier;Lnet/minecraft/client/model/Model;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/resources/Identifier;)V";
	*///?}

	@WrapOperation(method = DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/rendertype/RenderTypes;armorCutoutNoCull(Lnet/minecraft/resources/Identifier;)Lnet/minecraft/client/renderer/rendertype/RenderType;"))
	private RenderType osmiumpvp$withOverlay(Identifier texture, Operation<RenderType> original) {
		return OverlayColors.drawing != 0 ? RenderTypes.entityCutout(texture) : original.call(texture);
	}

	@ModifyExpressionValue(method = DRAW, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/texture/OverlayTexture;NO_OVERLAY:I"))
	private int osmiumpvp$useOverlay(int original) {
		return OverlayColors.drawing != 0 ? OverlayColors.drawing : original;
	}

	/** No glint and no trim while colored: they'd be drawn over the color. */
	@ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;hasFoil()Z"))
	private boolean osmiumpvp$noGlint(boolean original) {
		return original && OverlayColors.drawing == 0;
	}

	@ModifyExpressionValue(method = DRAW, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;get(Lnet/minecraft/core/component/DataComponentType;)Ljava/lang/Object;"))
	private Object osmiumpvp$noTrim(Object original) {
		return OverlayColors.drawing != 0 ? null : original;
	}
}
//?}
