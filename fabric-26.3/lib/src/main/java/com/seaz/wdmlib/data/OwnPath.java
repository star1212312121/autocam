package com.seaz.wdmlib.data;

import net.minecraft.core.PositionAndRotation;
import net.minecraft.world.entity.InterpolationHandler;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;

/** For entities that every client moves by itself: where the server says they are is ignored. */
public final class OwnPath implements InterpolationHandler {

    public static final OwnPath INSTANCE = new OwnPath();

    private OwnPath() {
    }

    @Override
    public PositionAndRotation target() {
        return null;
    }

    @Override
    public boolean interpolateTo(PositionPath position, float yRot, float xRot, boolean hasRotation) {
        return true;
    }

    @Override
    public void interpolate() {
    }

    @Override
    public void applyPredictedMovement(Vec3 movement) {
    }

    @Override
    public boolean hasActiveInterpolation() {
        return false;
    }

    @Override
    public void cancel() {
    }
}
