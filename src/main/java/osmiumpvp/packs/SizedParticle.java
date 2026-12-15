package osmiumpvp.packs;

/** Put on every flat particle by SingleQuadParticleMixin, so it remembers which kind it is. */
public interface SizedParticle {
	void osmiumpvp$setKind(Tweaks.Particle kind);
}
