package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;

/** A dead one leaves experience behind. */
public final class LivingExperienceDropEvent extends LivingEvent {

    private final int original;
    private int amount;

    public LivingExperienceDropEvent(LivingEntity entity, int amount) {
        super(entity);
        this.original = amount;
        this.amount = amount;
    }

    public int getOriginalExperience() {
        return original;
    }

    public int getDroppedExperience() {
        return amount;
    }

    public void setDroppedExperience(int amount) {
        this.amount = amount;
    }
}
