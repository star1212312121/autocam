package com.seaz.wdmlib.data;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;

/** A block entity that wants to know when it comes into its level and leaves it, on both sides. */
public interface LoadedBlockEntity {

    /** The level is set and may be asked for other blocks. */
    default void onLoad() {
    }

    /** Also called for one that is taken away, before {@code setRemoved()}. */
    default void onChunkUnloaded() {
    }

    static void register() {
        ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> loaded(blockEntity));
        ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register((blockEntity, level) -> unloaded(blockEntity));
    }

    static void loaded(Object blockEntity) {
        if (blockEntity instanceof LoadedBlockEntity one) {
            one.onLoad();
        }
    }

    static void unloaded(Object blockEntity) {
        if (blockEntity instanceof LoadedBlockEntity one) {
            one.onChunkUnloaded();
        }
    }
}
