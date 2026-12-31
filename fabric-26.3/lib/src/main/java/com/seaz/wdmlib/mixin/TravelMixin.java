package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.EntityTravelToDimensionEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.TeleportTransition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A player goes to another dimension without calling this, see {@link ServerPlayerMixin}. */
@Mixin(Entity.class)
public abstract class TravelMixin {

    @Inject(method = "teleport(Lnet/minecraft/world/level/portal/TeleportTransition;)Lnet/minecraft/world/entity/Entity;",
            at = @At("HEAD"), cancellable = true)
    private void wdmlib$travel(TeleportTransition transition, CallbackInfoReturnable<Entity> callback) {
        if (EntityTravelToDimensionEvent.refused((Entity) (Object) this, transition.newLevel())) {
            callback.setReturnValue(null);
        }
    }
}
