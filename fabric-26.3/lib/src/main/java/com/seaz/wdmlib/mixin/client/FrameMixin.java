package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.ClientEvents;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class FrameMixin {

    @Inject(method = "renderFrame", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/GameRenderer;update(Lnet/minecraft/client/DeltaTracker;)V"))
    private void wdmlib$frameStart(CallbackInfo callback) {
        ClientEvents.frameStart();
    }

    @Inject(method = "renderFrame", at = @At("RETURN"))
    private void wdmlib$frameEnd(CallbackInfo callback) {
        ClientEvents.frameEnd();
    }
}
