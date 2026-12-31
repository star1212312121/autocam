package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.LivingSwapItemsEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class SwapHandsMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(method = "handlePlayerAction", cancellable = true, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/server/level/ServerPlayer;getItemInHand(Lnet/minecraft/world/InteractionHand;)Lnet/minecraft/world/item/ItemStack;"),
            slice = @Slice(from = @At(value = "FIELD",
                    target = "Lnet/minecraft/world/InteractionHand;OFF_HAND:Lnet/minecraft/world/InteractionHand;")))
    private void wdmlib$swap(ServerboundPlayerActionPacket packet, CallbackInfo callback) {
        if (MinecraftForge.EVENT_BUS.post(new LivingSwapItemsEvent.Hands(player))) {
            callback.cancel();
        }
    }
}
