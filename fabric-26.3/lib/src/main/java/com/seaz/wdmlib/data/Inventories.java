package com.seaz.wdmlib.data;

import java.util.AbstractList;
import java.util.List;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** The lists a player's inventory was made of in 1.20.1. Changes go to the inventory. */
public final class Inventories {

    private Inventories() {
    }

    /** The hotbar and the 27 slots above it. */
    public static List<ItemStack> items(Inventory inventory) {
        return inventory.getNonEquipmentItems();
    }

    /** One slot. */
    public static List<ItemStack> offhand(Inventory inventory) {
        return new AbstractList<>() {

            @Override
            public ItemStack get(int index) {
                return inventory.getItem(slot(index));
            }

            @Override
            public ItemStack set(int index, ItemStack stack) {
                ItemStack before = inventory.getItem(slot(index));
                inventory.setItem(slot(index), stack);
                return before;
            }

            @Override
            public int size() {
                return 1;
            }

            private int slot(int index) {
                return Inventory.SLOT_OFFHAND + java.util.Objects.checkIndex(index, 1);
            }
        };
    }
}
