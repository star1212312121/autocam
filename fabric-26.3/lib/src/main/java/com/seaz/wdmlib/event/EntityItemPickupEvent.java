package com.seaz.wdmlib.event;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** A player stands on an item that may be picked up. Canceled: it stays where it is. */
public final class EntityItemPickupEvent extends PlayerEvent {

    private final ItemEntity item;

    public EntityItemPickupEvent(Player player, ItemEntity item) {
        super(player);
        this.item = item;
    }

    public ItemEntity getItem() {
        return item;
    }
}
