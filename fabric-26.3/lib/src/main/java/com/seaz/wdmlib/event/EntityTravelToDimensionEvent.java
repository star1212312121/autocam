package com.seaz.wdmlib.event;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/** An entity is about to go to another dimension. */
public final class EntityTravelToDimensionEvent extends Event {

    private final Entity entity;
    private final ResourceKey<Level> dimension;

    public EntityTravelToDimensionEvent(Entity entity, ResourceKey<Level> dimension) {
        this.entity = entity;
        this.dimension = dimension;
    }

    public Entity getEntity() {
        return entity;
    }

    public ResourceKey<Level> getDimension() {
        return dimension;
    }

    /** Asks everybody, if this is a way to another dimension at all. */
    public static boolean refused(Entity entity, Level target) {
        return entity.level() != target && !entity.level().isClientSide() && !entity.isRemoved()
                && MinecraftForge.EVENT_BUS.post(new EntityTravelToDimensionEvent(entity, target.dimension()));
    }
}
