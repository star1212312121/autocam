package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.client.model.ItemTints;
import com.seaz.wdmlib.event.Event;
import java.util.List;
import java.util.stream.IntStream;
import net.fabricmc.fabric.api.client.rendering.v1.BlockColorRegistry;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.state.BlockState;

/** Colors that code gives to a model's faces with a tintindex. */
public abstract class RegisterColorHandlersEvent extends Event {

    @FunctionalInterface
    public interface ItemColor {

        /** RGB, or -1 for no change. */
        int getColor(ItemStack stack, int tintIndex);
    }

    @FunctionalInterface
    public interface BlockColor {

        /** RGB, or -1 for no change; level and pos are null for a block that is not in the world. */
        int getColor(BlockState state, BlockAndTintGetter level, BlockPos pos, int tintIndex);
    }

    /** The item definition has to name the source too: {@code "tints": [{"type": "wdmlib:code", "index": 0}]}. */
    public static final class Item extends RegisterColorHandlersEvent {

        public void register(ItemColor color, ItemLike... items) {
            ItemTints.register(color, items);
        }
    }

    public static final class Block extends RegisterColorHandlersEvent {

        private static final int INDEXES = 8;

        public void register(BlockColor color, net.minecraft.world.level.block.Block... blocks) {
            List<BlockTintSource> sources = IntStream.range(0, INDEXES)
                    .<BlockTintSource>mapToObj(index -> new Source(color, index))
                    .toList();
            BlockColorRegistry.register(sources, blocks);
        }

        private record Source(BlockColor code, int index) implements BlockTintSource {

            @Override
            public int color(BlockState state) {
                return code.getColor(state, null, null, index) | 0xFF000000;
            }

            @Override
            public int colorInWorld(BlockState state, BlockAndTintGetter level, BlockPos pos) {
                return code.getColor(state, level, pos, index) | 0xFF000000;
            }
        }
    }
}
