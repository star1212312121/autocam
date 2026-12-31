package com.seaz.wdmlib.client.model;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.seaz.wdmlib.WdmLib;
import com.seaz.wdmlib.client.event.RegisterColorHandlersEvent;
import java.util.IdentityHashMap;
import java.util.Map;
import net.minecraft.client.color.item.ItemTintSource;
import net.minecraft.client.color.item.ItemTintSources;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/** The tint source "wdmlib:code": asks the code a mod registered for the item, as it was before item definitions. */
public record ItemTints(int index) implements ItemTintSource {

    private static final MapCodec<ItemTints> CODEC =
            Codec.INT.optionalFieldOf("index", 0).xmap(ItemTints::new, ItemTints::index);
    private static final Map<Item, RegisterColorHandlersEvent.ItemColor> COLORS = new IdentityHashMap<>();

    public static void register() {
        ItemTintSources.ID_MAPPER.put(Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "code"), CODEC);
    }

    public static void register(RegisterColorHandlersEvent.ItemColor color, ItemLike... items) {
        for (ItemLike item : items) {
            COLORS.put(item.asItem(), color);
        }
    }

    @Override
    public int calculate(ItemStack stack, ClientLevel level, LivingEntity entity) {
        RegisterColorHandlersEvent.ItemColor color = COLORS.get(stack.getItem());
        return color == null ? -1 : color.getColor(stack, index) | 0xFF000000;
    }

    @Override
    public MapCodec<ItemTints> type() {
        return CODEC;
    }
}
