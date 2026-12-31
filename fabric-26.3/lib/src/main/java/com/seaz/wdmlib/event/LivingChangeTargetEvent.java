package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;

/** A mob picks somebody to fight. Mobs that think with a "brain" (villagers, piglins ...) are not asked. */
public final class LivingChangeTargetEvent extends LivingEvent {

    private final LivingEntity target;

    public LivingChangeTargetEvent(LivingEntity entity, LivingEntity target) {
        super(entity);
        this.target = target;
    }

    public LivingEntity getNewTarget() {
        return target;
    }
}
