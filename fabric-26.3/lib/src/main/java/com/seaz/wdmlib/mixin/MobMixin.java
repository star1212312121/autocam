package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.LivingChangeTargetEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
public abstract class MobMixin {

    @Inject(method = "setTarget", at = @At("HEAD"), cancellable = true)
    private void wdmlib$target(@Nullable LivingEntity target, CallbackInfo callback) {
        if (target != null
                && MinecraftForge.EVENT_BUS.post(new LivingChangeTargetEvent((LivingEntity) (Object) this, target))) {
            callback.cancel();
        }
    }
}
