package osmiumpvp.macepreview.mixin;

//? if >=1.21.2 {

import osmiumpvp.macepreview.Tinted;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(LivingEntityRenderState.class)
public class TintedStateMixin implements Tinted {
	@Unique
	private int osmiumpvp$overlay;

	@Override
	public int osmiumpvp$overlay() {
		return osmiumpvp$overlay;
	}

	@Override
	public void osmiumpvp$setOverlay(int overlay) {
		osmiumpvp$overlay = overlay;
	}
}
//?}
