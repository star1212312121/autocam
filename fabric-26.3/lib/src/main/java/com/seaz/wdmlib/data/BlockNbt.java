package com.seaz.wdmlib.data;

import com.seaz.wdmlib.WdmLib;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * The CompoundTag behind the game's ValueInput and ValueOutput, so blocks and entities keep reading and writing the
 * same tags as on 1.20.1.
 */
public final class BlockNbt {

    private static final String ITEMS = "Items";
    private static final String SLOT = "Slot";

    private BlockNbt() {
    }

    public static CompoundTag of(ValueOutput output) {
        if (output instanceof TagValueOutput tagged) {
            return tagged.output;
        }

        throw new IllegalStateException("not saved as NBT: " + output.getClass().getName());
    }

    /** The tag being read. Do not change it. */
    public static CompoundTag of(ValueInput input) {
        if (input instanceof TagValueInput tagged) {
            return tagged.input;
        }

        throw new IllegalStateException("not read from NBT: " + input.getClass().getName());
    }

    /** What getUpdateTag sends when the client needs everything the block saves. */
    public static CompoundTag saved(BlockEntity block, HolderLookup.Provider registries) {
        return block.saveWithoutMetadata(registries);
    }

    public static void saveItems(CompoundTag tag, NonNullList<ItemStack> items) {
        ListTag list = new ListTag();

        for (int slot = 0; slot < items.size(); slot++) {
            ItemStack stack = items.get(slot);

            if (!stack.isEmpty()) {
                CompoundTag entry = ItemNbt.save(stack);
                entry.putByte(SLOT, (byte) slot);
                list.add(entry);
            }
        }

        tag.put(ITEMS, list);
    }

    /** The list is written either way. */
    public static void saveItems(CompoundTag tag, NonNullList<ItemStack> items, boolean evenIfEmpty) {
        saveItems(tag, items);
    }

    public static void loadItems(CompoundTag tag, NonNullList<ItemStack> items) {
        for (CompoundTag entry : tag.getListOrEmpty(ITEMS).compoundStream().toList()) {
            int slot = entry.getByteOr(SLOT, (byte) 0) & 255;

            if (slot < items.size()) {
                items.set(slot, ItemNbt.read(entry));
            } else {
                WdmLib.LOG.warn("item in slot {} of {} left out", slot, items.size());
            }
        }
    }
}
