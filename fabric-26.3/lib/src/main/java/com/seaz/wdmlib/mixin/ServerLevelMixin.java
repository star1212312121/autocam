package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.data.DropCapture;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {

    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void wdmlib$hold(Entity entity, CallbackInfoReturnable<Boolean> callback) {
        if (DropCapture.take(entity)) {
            callback.setReturnValue(true);
        }
    }
}
