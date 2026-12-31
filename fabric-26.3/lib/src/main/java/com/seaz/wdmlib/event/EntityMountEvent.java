package com.seaz.wdmlib.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** An entity gets on or off another one. Only getting on can be canceled. */
public final class EntityMountEvent extends Event {

    private final Entity rider;
    private final Entity vehicle;
    private final boolean mounting;

    public EntityMountEvent(Entity rider, Entity vehicle, boolean mounting) {
        this.rider = rider;
        this.vehicle = vehicle;
        this.mounting = mounting;
    }

    public Entity getEntityMounting() {
        return rider;
    }

    public Entity getEntityBeingMounted() {
        return vehicle;
    }

    public boolean isMounting() {
        return mounting;
    }

    public boolean isDismounting() {
        return !mounting;
    }

    public Level getLevel() {
        return rider.level();
    }
}
