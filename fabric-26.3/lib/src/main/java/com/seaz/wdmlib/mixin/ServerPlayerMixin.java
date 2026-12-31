package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.data.StaysInHand;
import com.seaz.wdmlib.event.EntityTravelToDimensionEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.PlayerContainerEvent;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {

    @Inject(method = "drop(Z)V", at = @At("HEAD"), cancellable = true)
    private void wdmlib$keep(boolean all, CallbackInfo info) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        ItemStack held = player.getInventory().getSelectedItem();

        if (held.getItem() instanceof StaysInHand item && !item.onDroppedByPlayer(held, player)) {
            // the client already took it out of the hand
            player.containerMenu.sendAllDataToRemote();
            info.cancel();
        }
    }

    @Inject(method = "openMenu", at = @At(value = "INVOKE", ordinal = 0,
            target = "Ljava/util/OptionalInt;of(I)Ljava/util/OptionalInt;"))
    private void wdmlib$open(MenuProvider provider, CallbackInfoReturnable<OptionalInt> callback) {
        wdmlib$opened();
    }

    @Inject(method = {"openHorseInventory", "openNautilusInventory"}, at = @At("TAIL"))
    private void wdmlib$openAnimal(CallbackInfo callback) {
        wdmlib$opened();
    }

    @Unique
    private void wdmlib$opened() {
        ServerPlayer player = (ServerPlayer) (Object) this;
        MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Open(player, player.containerMenu));
    }

    @Inject(method = "doCloseContainer", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/inventory/InventoryMenu;transferState(Lnet/minecraft/world/inventory/AbstractContainerMenu;)V"))
    private void wdmlib$close(CallbackInfo callback) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        MinecraftForge.EVENT_BUS.post(new PlayerContainerEvent.Close(player, player.containerMenu));
    }

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/server/level/ServerPlayer;",
            at = @At("HEAD"), cancellable = true)
    private void wdmlib$travel(TeleportTransition transition, CallbackInfoReturnable<ServerPlayer> callback) {
        if (EntityTravelToDimensionEvent.refused((ServerPlayer) (Object) this, transition.newLevel())) {
            callback.setReturnValue(null);
        }
    }
}
