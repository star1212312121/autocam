package com.seaz.wdmlib.render;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;

/** A flat particle as 1.20.1 had it: it gets its picture after it was made. */
public abstract class TextureSheetParticle extends SingleQuadParticle {

    protected TextureSheetParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, null);
    }

    protected TextureSheetParticle(ClientLevel level, double x, double y, double z, double xSpeed, double ySpeed,
                                   double zSpeed) {
        super(level, x, y, z, xSpeed, ySpeed, zSpeed, null);
    }

    public abstract ParticleRenderType getRenderType();

    public void pickSprite(SpriteSet sprites) {
        setSprite(sprites.get(random));
    }

    @Override
    protected final Layer getLayer() {
        return getRenderType().layer();
    }
}
