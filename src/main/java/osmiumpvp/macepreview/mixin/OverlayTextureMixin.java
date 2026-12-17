package osmiumpvp.macepreview.mixin;

//? if >=26.4 {
/*import osmiumpvp.macepreview.OverlayColors;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.textures.GpuTexture;

import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/^* Adds Mace Preview's colors to the overlay texture as the game makes it. ^/
@Mixin(OverlayTexture.class)
public class OverlayTextureMixin {
	@WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/NativeImage;writeToGpuTexture(Lcom/mojang/renderpearl/api/commands/CommandEncoder;Lcom/mojang/renderpearl/api/textures/GpuTexture;)V"))
	private void osmiumpvp$paint(NativeImage image, CommandEncoder encoder, GpuTexture texture, Operation<Void> original) {
		OverlayColors.paint(image);
		original.call(image, encoder, texture);
	}
}
*///?}
