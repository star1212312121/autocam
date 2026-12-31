package com.seaz.wdmlib.event;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** An entity is about to be in the world: on the server new or loaded with its chunk, on a client whenever it gets to know one. */
public final class EntityJoinLevelEvent extends Event {

    private final Entity entity;
    private final boolean loaded;

    public EntityJoinLevelEvent(Entity entity, boolean loaded) {
        this.entity = entity;
        this.loaded = loaded;
    }

    public Entity getEntity() {
        return entity;
    }

    public Level getLevel() {
        return entity.level();
    }

    public boolean loadedFromDisk() {
        return loaded;
    }
}
