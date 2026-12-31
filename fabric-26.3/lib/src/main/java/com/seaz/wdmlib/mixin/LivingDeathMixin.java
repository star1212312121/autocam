package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.LivingDeathEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A server player dies without calling the method of its parent, so both are needed. */
@Mixin({LivingEntity.class, ServerPlayer.class})
public abstract class LivingDeathMixin {

    @Inject(method = "die", at = @At("HEAD"), cancellable = true)
    private void wdmlib$death(DamageSource source, CallbackInfo callback) {
        if (MinecraftForge.EVENT_BUS.post(new LivingDeathEvent((LivingEntity) (Object) this, source))) {
            callback.cancel();
        }
    }
}
