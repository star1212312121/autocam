package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;

public abstract class LivingEvent extends Event {

    private final LivingEntity entity;

    protected LivingEvent(LivingEntity entity) {
        this.entity = entity;
    }

    public LivingEntity getEntity() {
        return entity;
    }
}
