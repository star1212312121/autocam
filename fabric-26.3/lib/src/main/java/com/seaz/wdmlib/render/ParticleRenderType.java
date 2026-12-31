package com.seaz.wdmlib.render;

import net.minecraft.client.particle.SingleQuadParticle;

/** How a {@link TextureSheetParticle} is blended, by the names of 1.20.1. */
public enum ParticleRenderType {
    TERRAIN_SHEET(SingleQuadParticle.Layer.TRANSLUCENT_TERRAIN),
    PARTICLE_SHEET_OPAQUE(SingleQuadParticle.Layer.OPAQUE),
    PARTICLE_SHEET_LIT(SingleQuadParticle.Layer.OPAQUE),
    PARTICLE_SHEET_TRANSLUCENT(SingleQuadParticle.Layer.TRANSLUCENT);

    private final SingleQuadParticle.Layer layer;

    ParticleRenderType(SingleQuadParticle.Layer layer) {
        this.layer = layer;
    }

    public SingleQuadParticle.Layer layer() {
        return layer;
    }
}
