package osmiumpvp.inventoryhud.mixin;

//? if >=1.21.6 {

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.gui.GuiItemRenderState;

import osmiumpvp.inventoryhud.InventoryHud;

/** Draws the inventory HUD's items see-through: their color (normally plain white, -1) is scaled by the opacity. */
@Mixin(GuiRenderer.class)
public class GuiRendererMixin {
	@ModifyExpressionValue(method = "submitBlitFromItemAtlas", at = @At(value = "CONSTANT", args = "intValue=-1"))
	private int osmiumpvp$fade(int color, @Local(argsOnly = true) GuiItemRenderState itemState) {
		return InventoryHud.itemColor(itemState, color);
	}
}
//?}
