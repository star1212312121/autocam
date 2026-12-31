package com.seaz.wdmlib.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** An entity is gone from a level, on both sides. */
public final class EntityLeaveLevelEvent extends Event {

    private final Entity entity;
    private final Level level;

    public EntityLeaveLevelEvent(Entity entity, Level level) {
        this.entity = entity;
        this.level = level;
    }

    public Entity getEntity() {
        return entity;
    }

    public Level getLevel() {
        return level;
    }
}
