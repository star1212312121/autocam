package com.seaz.wdmlib.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.event.PlayerInteractEvent;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The client's half of ServerUseBlockMixin. */
@Mixin(MultiPlayerGameMode.class)
abstract class ClientUseBlockMixin {

    @WrapOperation(method = "performUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;isSecondaryUseActive()Z"))
    private boolean wdmlib$useBlock(LocalPlayer player, Operation<Boolean> original) {
        return PlayerInteractEvent.RightClickBlock.skipsBlock(player, original.call(player));
    }

    /** An item that must not be used on the block is treated like one that has to wait. */
    @ModifyExpressionValue(method = "performUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemCooldowns;isOnCooldown(Lnet/minecraft/world/item/ItemStack;)Z"))
    private boolean wdmlib$useItem(boolean waits, @Local(argsOnly = true) LocalPlayer player) {
        return waits || PlayerInteractEvent.RightClickBlock.skipsItem(player);
    }
}
