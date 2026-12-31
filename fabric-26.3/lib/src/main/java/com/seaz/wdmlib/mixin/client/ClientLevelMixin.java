package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.event.EntityJoinLevelEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every entity a client gets to know comes in here, the player themselves too. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelMixin {

    @Inject(method = "addEntity", at = @At("HEAD"), cancellable = true)
    private void wdmlib$join(Entity entity, CallbackInfo callback) {
        if (MinecraftForge.EVENT_BUS.wants(EntityJoinLevelEvent.class)
                && MinecraftForge.EVENT_BUS.post(new EntityJoinLevelEvent(entity, false))) {
            callback.cancel();
        }
    }
}
