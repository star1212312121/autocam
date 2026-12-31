package com.seaz.wdmlib.event;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;

/** A player threw something away; the item is not in the world yet. Not asked when a dead player loses everything. */
public final class ItemTossEvent extends Event {

    private final ItemEntity item;
    private final Player player;

    public ItemTossEvent(ItemEntity item, Player player) {
        this.item = item;
        this.player = player;
    }

    public ItemEntity getEntity() {
        return item;
    }

    public Player getPlayer() {
        return player;
    }
}
