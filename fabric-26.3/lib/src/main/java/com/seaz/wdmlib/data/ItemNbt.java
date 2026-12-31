package com.seaz.wdmlib.data;

import net.minecraft.nbt.IntArrayTag;
import com.mojang.serialization.Dynamic;
import com.mojang.serialization.DynamicOps;
import com.seaz.wdmlib.WdmLib;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.SharedConstants;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

/** What used to be the item tag. The game keeps a mod's own values in the "custom data" component now. */
public final class ItemNbt {

    private static final int VERSION_1_20_1 = 3465;
    private static final String OLD_COUNT = "Count";

    private ItemNbt() {
    }

    /** The whole stack as a tag, empty for an empty stack. */
    public static CompoundTag save(ItemStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        }

        return (CompoundTag) ItemStack.CODEC.encodeStart(ops(), stack)
                .resultOrPartial(error -> WdmLib.LOG.error("cannot save {}: {}", stack, error))
                .orElseGet(CompoundTag::new);
    }

    /** The stack a tag from {@link #save} describes. Tags written on 1.20.1 are brought up to date first. */
    public static ItemStack read(CompoundTag tag) {
        if (tag == null || !tag.contains("id")) {
            return ItemStack.EMPTY;
        }

        return ItemStack.CODEC.parse(ops(), tag.contains(OLD_COUNT) ? upgrade(tag) : tag)
                .resultOrPartial(error -> WdmLib.LOG.error("cannot read item {}: {}", tag, error))
                .orElse(ItemStack.EMPTY);
    }

    private static Tag upgrade(CompoundTag old) {
        if (old.getByteOr(OLD_COUNT, (byte) 0) <= 0) {
            return new CompoundTag();
        }

        return DataFixers.getDataFixer().update(References.ITEM_STACK, new Dynamic<>(NbtOps.INSTANCE, old),
                VERSION_1_20_1, SharedConstants.getCurrentVersion().dataVersion().version()).getValue();
    }

    private static DynamicOps<Tag> ops() {
        return WdmLib.registries().createSerializationContext(NbtOps.INSTANCE);
    }

    public static boolean has(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data != null && !data.isEmpty();
    }

    /** A copy, or null if there is none. Changes to it do not reach the item: use {@link #edit}. */
    public static CompoundTag get(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null || data.isEmpty() ? null : data.copyTag();
    }

    /** A copy, empty if there is none. */
    public static CompoundTag getOrEmpty(ItemStack stack) {
        CompoundTag tag = get(stack);
        return tag == null ? new CompoundTag() : tag;
    }

    /** A copy of one compound inside, or null. */
    public static CompoundTag getElement(ItemStack stack, String name) {
        CompoundTag tag = get(stack);
        return tag == null ? null : tag.getCompound(name).orElse(null);
    }

    public static void edit(ItemStack stack, Consumer<CompoundTag> change) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, change);
    }

    public static void set(ItemStack stack, CompoundTag tag) {
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag == null ? new CompoundTag() : tag);
    }

    public static void setName(ItemStack stack, Component name) {
        stack.set(DataComponents.CUSTOM_NAME, name);
    }

    public static void setLore(ItemStack stack, List<Component> lines) {
        stack.set(DataComponents.LORE, new ItemLore(lines));
    }

    public static void putUUID(CompoundTag tag, String name, UUID id) {
        tag.putIntArray(name, UUIDUtil.uuidToIntArray(id));
    }

    public static boolean hasUUID(CompoundTag tag, String name) {
        return tag.getIntArray(name).filter(parts -> parts.length == 4).isPresent();
    }

    /** The UUID, or the zero UUID if there is none. */
    public static UUID getUUID(CompoundTag tag, String name) {
        return tag.getIntArray(name)
                .filter(parts -> parts.length == 4)
                .map(UUIDUtil::uuidFromIntArray)
                .orElseGet(() -> new UUID(0L, 0L));
    }

    /** What NbtUtils.createUUID made. */
    public static Tag uuidTag(UUID id) {
        return new IntArrayTag(UUIDUtil.uuidToIntArray(id));
    }

    public static UUID uuid(Tag tag) {
        return UUIDUtil.uuidFromIntArray(((IntArrayTag) tag).getAsIntArray());
    }
}
