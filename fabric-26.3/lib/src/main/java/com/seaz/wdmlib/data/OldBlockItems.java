package com.seaz.wdmlib.data;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Items of mods that carry the data of their block. In 1.20.1 nothing asked for the id of the block entity in there;
 * now an item without it is not read, so it is looked up when an old item is upgraded.
 */
public final class OldBlockItems {

    private static final Map<String, Optional<String>> FOUND = new ConcurrentHashMap<>();

    private OldBlockItems() {
    }

    /** The id of the block entity that the block of this item has. */
    public static Optional<String> blockEntity(String item) {
        return FOUND.computeIfAbsent(item, OldBlockItems::find);
    }

    private static Optional<String> find(String name) {
        Identifier id = Identifier.tryParse(name);

        if (id == null || !(BuiltInRegistries.ITEM.getValue(id) instanceof BlockItem item)) {
            return Optional.empty();
        }

        BlockState state = item.getBlock().defaultBlockState();
        Optional<String> other = Optional.empty();

        for (BlockEntityType<?> type : BuiltInRegistries.BLOCK_ENTITY_TYPE) {
            if (!type.isValid(state) || takesEveryBlock(type)) {
                continue;
            }

            Identifier key = BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type);

            if (key.getNamespace().equals(id.getNamespace())) {
                return Optional.of(key.toString());
            }

            if (other.isEmpty()) {
                other = Optional.of(key.toString());
            }
        }

        return other;
    }

    /** Like the one of Epic Fight that stands in for any block while the ground breaks: it says nothing about this item. */
    private static boolean takesEveryBlock(BlockEntityType<?> type) {
        return type.isValid(Blocks.BEDROCK.defaultBlockState());
    }
}
