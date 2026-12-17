package osmiumpvp.macepreview.mixin;

import net.minecraft.client.renderer.texture.OverlayTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
//? if >=26.4 {
/*import com.mojang.renderpearl.api.textures.GpuTextureView;
import org.spongepowered.asm.mixin.Mutable;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}

@Mixin(OverlayTexture.class)
public interface OverlayTextureAccessor {
	//? if >=26.4 {
	/*@Accessor("textureView")
	GpuTextureView osmiumpvp$view();

	@Mutable
	@Accessor("textureView")
	void osmiumpvp$setView(GpuTextureView view);
	*///?} else {
	@Accessor("texture")
	DynamicTexture osmiumpvp$texture();
	//?}
}
