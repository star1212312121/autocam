package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.PlayerXpEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {

    @Inject(method = "playerTouch", at = @At("HEAD"), cancellable = true)
    private void wdmlib$pickUp(Player player, CallbackInfo callback) {
        if (player instanceof ServerPlayer && player.takeXpDelay == 0
                && MinecraftForge.EVENT_BUS.post(new PlayerXpEvent.PickupXp(player, (ExperienceOrb) (Object) this))) {
            callback.cancel();
        }
    }
}
