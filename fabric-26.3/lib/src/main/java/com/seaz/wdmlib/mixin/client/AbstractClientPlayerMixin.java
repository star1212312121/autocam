package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.ComputeFovModifierEvent;
import com.seaz.wdmlib.event.EventBus;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {

    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void wdmlib$changeFov(boolean firstPerson, float scale, CallbackInfoReturnable<Float> info) {
        EventBus bus = MinecraftForge.EVENT_BUS;

        if (bus.wants(ComputeFovModifierEvent.class)) {
            ComputeFovModifierEvent event =
                    new ComputeFovModifierEvent((AbstractClientPlayer) (Object) this, info.getReturnValueF());
            bus.post(event);
            info.setReturnValue(event.getNewFovModifier());
        }
    }
}
