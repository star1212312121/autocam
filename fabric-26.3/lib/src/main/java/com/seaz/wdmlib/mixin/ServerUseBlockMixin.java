package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.event.PlayerInteractEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lets a block answer a sneaking player with something in hand, see RightClickBlock.setUseBlock. */
@Mixin(ServerPlayerGameMode.class)
abstract class ServerUseBlockMixin {

    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;isSecondaryUseActive()Z"))
    private boolean wdmlib$useBlock(ServerPlayer player, Operation<Boolean> original) {
        return PlayerInteractEvent.RightClickBlock.skipsBlock(player, original.call(player));
    }

    /** An item that must not be used on the block is treated like one that has to wait. */
    @ModifyExpressionValue(method = "useItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean wdmlib$useItem(boolean waits, @Local(argsOnly = true) ServerPlayer player) {
        return waits || PlayerInteractEvent.RightClickBlock.skipsItem(player);
    }
}
