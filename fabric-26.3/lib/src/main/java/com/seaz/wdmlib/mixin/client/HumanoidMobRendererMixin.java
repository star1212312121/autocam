package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.data.ForgeVehicle;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Also fills the state of players. */
@Mixin(HumanoidMobRenderer.class)
public abstract class HumanoidMobRendererMixin {

    @Inject(method = "extractHumanoidRenderState", at = @At("TAIL"))
    private static void wdmlib$standingRider(LivingEntity entity, HumanoidRenderState state, float partialTick,
                                             ItemModelResolver items, CallbackInfo callback) {
        if (entity.getVehicle() instanceof ForgeVehicle vehicle && !vehicle.shouldRiderSit()) {
            state.isPassenger = false;
        }
    }
}
