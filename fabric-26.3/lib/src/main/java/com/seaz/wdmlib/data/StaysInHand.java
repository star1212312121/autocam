package com.seaz.wdmlib.data;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** An item that may refuse to be thrown away with the drop key. */
public interface StaysInHand {

    /** False: it stays where it is. */
    boolean onDroppedByPlayer(ItemStack stack, Player player);
}
