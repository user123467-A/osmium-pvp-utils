package osmiumpvp.inventoryhud.mixin;

//? if >=1.21.6 {

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.renderer.state.gui.GuiItemRenderState;

import osmiumpvp.inventoryhud.InventoryHud;

/** Notes item draws made while the inventory HUD is drawing faded. */
@Mixin(GuiItemRenderState.class)
public class GuiItemRenderStateMixin {
	@Inject(method = "<init>", at = @At("RETURN"))
	private void osmiumpvp$queued(CallbackInfo ci) {
		InventoryHud.itemQueued(this);
	}
}
//?}
