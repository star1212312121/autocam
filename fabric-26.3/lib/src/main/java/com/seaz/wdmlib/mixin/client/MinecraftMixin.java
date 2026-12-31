package com.seaz.wdmlib.mixin.client;

import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.client.event.ClientEvents;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.PlayerInteractEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Before other mods, because Epic Fight takes the use key for itself. */
@Mixin(value = Minecraft.class, priority = 900)
abstract class MinecraftMixin {

    @Shadow
    public HitResult hitResult;

    @Shadow
    public LocalPlayer player;

    @Shadow
    public MultiPlayerGameMode gameMode;

    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void wdmlib$useKey(CallbackInfo info) {
        if (!gameMode.isDestroying() && !player.isHandsBusy() && ClientEvents.clickCanceled(player, false)) {
            info.cancel();
        }
    }

    /** The second question whether something is in the hand comes after the clicked block and entity had their turn. */
    @Inject(method = "startUseItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;isEmpty()Z", ordinal = 1))
    private void wdmlib$emptyHand(CallbackInfo info, @Local ItemStack held, @Local InteractionHand hand) {
        if (held.isEmpty() && (hitResult == null || hitResult.getType() == HitResult.Type.MISS)) {
            MinecraftForge.EVENT_BUS.post(new PlayerInteractEvent.RightClickEmpty(player, hand));
        }
    }
}
