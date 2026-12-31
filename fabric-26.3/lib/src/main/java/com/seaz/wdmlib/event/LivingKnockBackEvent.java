package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;

/** The entity is about to be thrown back. Canceled, it stays where it is; strength and direction can be changed. */
public final class LivingKnockBackEvent extends LivingEvent {

    private double strength;
    private double ratioX;
    private double ratioZ;

    public LivingKnockBackEvent(LivingEntity entity, double strength, double ratioX, double ratioZ) {
        super(entity);
        this.strength = strength;
        this.ratioX = ratioX;
        this.ratioZ = ratioZ;
    }

    public double getStrength() {
        return strength;
    }

    public double getRatioX() {
        return ratioX;
    }

    public double getRatioZ() {
        return ratioZ;
    }

    public void setStrength(double strength) {
        this.strength = strength;
    }

    public void setRatioX(double ratioX) {
        this.ratioX = ratioX;
    }

    public void setRatioZ(double ratioZ) {
        this.ratioZ = ratioZ;
    }
}
