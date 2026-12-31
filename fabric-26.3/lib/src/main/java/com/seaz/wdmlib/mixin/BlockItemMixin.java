package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalRef;
import com.seaz.wdmlib.event.BlockEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class BlockItemMixin {

    /** Where a block went and what was there before. */
    private record Placed(Level level, BlockPos pos, BlockState before) {
    }

    @WrapOperation(method = "place", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/BlockItem;placeBlock(Lnet/minecraft/world/item/context/BlockPlaceContext;"
                    + "Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean wdmlib$remember(BlockItem item, BlockPlaceContext context, BlockState state, Operation<Boolean> original,
                                    @Share("placed") LocalRef<Placed> placed) {
        if (MinecraftForge.EVENT_BUS.wants(BlockEvent.EntityPlaceEvent.class)) {
            BlockPos pos = context.getClickedPos().immutable();
            placed.set(new Placed(context.getLevel(), pos, context.getLevel().getBlockState(pos)));
        }

        return original.call(item, context, state);
    }

    /** The first thing after the block is complete is its sound. */
    @Inject(method = "place", cancellable = true, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getSoundType()Lnet/minecraft/world/level/block/SoundType;"))
    private void wdmlib$placed(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> callback,
                               @Share("placed") LocalRef<Placed> placed) {
        @Nullable Player player = context.getPlayer();

        if (placed.get() == null || !(player instanceof ServerPlayer)) {
            return;
        }

        Level level = placed.get().level();
        BlockPos pos = placed.get().pos();

        if (MinecraftForge.EVENT_BUS.post(new BlockEvent.EntityPlaceEvent(level, pos, level.getBlockState(pos), player))) {
            // first the contents, or they would fall out of the block that goes away
            level.removeBlockEntity(pos);
            level.setBlockAndUpdate(pos, placed.get().before());
            callback.setReturnValue(InteractionResult.FAIL);
        }
    }
}
