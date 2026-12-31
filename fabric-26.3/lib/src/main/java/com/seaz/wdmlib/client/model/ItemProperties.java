package com.seaz.wdmlib.client.model;

import com.mojang.serialization.MapCodec;
import com.seaz.wdmlib.WdmLib;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperties;
import net.minecraft.client.renderer.item.properties.numeric.RangeSelectItemModelProperty;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Numbers that choose an item's model. The item definitions ask for them with
 * {@code "type": "range_dispatch", "property": "wdmlib:predicate", "predicate": "mod:name"}.
 */
public final class ItemProperties {

    @FunctionalInterface
    public interface PropertyFunction {
        float call(ItemStack stack, ClientLevel level, LivingEntity entity, int seed);
    }

    private record Key(Item item, Identifier name) {
    }

    private record Property(Identifier predicate) implements RangeSelectItemModelProperty {

        private static final MapCodec<Property> CODEC =
                Identifier.CODEC.fieldOf("predicate").xmap(Property::new, Property::predicate);

        @Override
        public float get(ItemStack stack, ClientLevel level, ItemOwner owner, int seed) {
            PropertyFunction function = FUNCTIONS.get(new Key(stack.getItem(), predicate));
            return function == null ? 0.0F : function.call(stack, level, owner == null ? null : owner.asLivingEntity(), seed);
        }

        @Override
        public MapCodec<Property> type() {
            return CODEC;
        }
    }

    private static final Map<Key, PropertyFunction> FUNCTIONS = new HashMap<>();

    private ItemProperties() {
    }

    public static void register() {
        RangeSelectItemModelProperties.ID_MAPPER.put(
                Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "predicate"), Property.CODEC);
    }

    public static void register(Item item, Identifier name, PropertyFunction function) {
        FUNCTIONS.put(new Key(item, name), function);
    }
}
