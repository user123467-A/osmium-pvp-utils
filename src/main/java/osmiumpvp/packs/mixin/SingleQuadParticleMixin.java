package osmiumpvp.packs.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.TerrainParticle;
import osmiumpvp.packs.SizedParticle;
import osmiumpvp.packs.Tweaks;

/**
 * Particle sizes from Tweaks. Only the drawn size changes, so particles move and collide as usual.
 * Runs late (priority) so it still works when another mod replaces the drawing method.
 */
@Mixin(value = SingleQuadParticle.class, priority = 1500)
public class SingleQuadParticleMixin implements SizedParticle {
	@Unique
	private Tweaks.Particle osmiumpvp$kind;
	@Unique
	private boolean osmiumpvp$kindKnown;

	@Override
	public void osmiumpvp$setKind(Tweaks.Particle kind) {
		osmiumpvp$kind = kind;
		osmiumpvp$kindKnown = true;
	}

	//? if >=26.1 {
	@ModifyExpressionValue(method = "extractRotatedQuad(Lnet/minecraft/client/renderer/state/level/QuadParticleRenderState;Lorg/joml/Quaternionf;FFFF)V",
	//?} elif >=1.21.9 {
	/*@ModifyExpressionValue(method = "extractRotatedQuad(Lnet/minecraft/client/renderer/state/QuadParticleRenderState;Lorg/joml/Quaternionf;FFFF)V",
	*///?} else {
	/*@ModifyExpressionValue(method = "renderRotatedQuad(Lcom/mojang/blaze3d/vertex/VertexConsumer;Lorg/joml/Quaternionf;FFFF)V",
	*///?}
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/particle/SingleQuadParticle;getQuadSize(F)F"))
	private float osmiumpvp$resize(float size) {
		if (!Tweaks.active()) {
			return size;
		}
		// Blocks being broken add their particles directly, without a type.
		Tweaks.Particle kind = osmiumpvp$kindKnown ? osmiumpvp$kind
				: (Object) this instanceof TerrainParticle ? Tweaks.Particle.BLOCK_BREAKING : null;
		return size * Tweaks.particleScale(kind);
	}
}
