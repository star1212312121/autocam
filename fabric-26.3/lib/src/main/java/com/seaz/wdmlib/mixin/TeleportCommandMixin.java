package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.seaz.wdmlib.event.EntityTeleportEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.server.commands.TeleportCommand;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TeleportCommand.class)
public abstract class TeleportCommandMixin {

    @Inject(method = "performTeleport", at = @At("HEAD"), cancellable = true)
    private static void wdmlib$teleport(CallbackInfo callback, @Local(argsOnly = true) Entity entity,
                                        @Local(argsOnly = true, ordinal = 0) double x,
                                        @Local(argsOnly = true, ordinal = 1) double y,
                                        @Local(argsOnly = true, ordinal = 2) double z) {
        if (MinecraftForge.EVENT_BUS.post(new EntityTeleportEvent(entity, x, y, z))) {
            callback.cancel();
        }
    }
}
