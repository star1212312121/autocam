package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;

/** The entity gets health back. The amount can be changed. */
public final class LivingHealEvent extends LivingEvent {

    private float amount;

    public LivingHealEvent(LivingEntity entity, float amount) {
        super(entity);
        this.amount = amount;
    }

    public float getAmount() {
        return amount;
    }

    public void setAmount(float amount) {
        this.amount = amount;
    }
}
