package com.seaz.wdmlib.data;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/** An item that does something while it lies on the ground. */
public interface ItemOnGround {

    /** Every tick, before the entity's own. True leaves the entity's own tick out. */
    boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity);
}
