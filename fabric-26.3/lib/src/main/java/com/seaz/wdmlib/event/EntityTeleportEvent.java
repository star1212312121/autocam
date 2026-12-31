package com.seaz.wdmlib.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** The teleport command, an ender pearl or a chorus fruit is about to move an entity. */
public final class EntityTeleportEvent extends Event {

    private final Entity entity;
    private final Vec3 target;

    public EntityTeleportEvent(Entity entity, double x, double y, double z) {
        this.entity = entity;
        this.target = new Vec3(x, y, z);
    }

    public Entity getEntity() {
        return entity;
    }

    public double getTargetX() {
        return target.x;
    }

    public double getTargetY() {
        return target.y;
    }

    public double getTargetZ() {
        return target.z;
    }

    public Vec3 getTarget() {
        return target;
    }
}
