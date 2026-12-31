package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.pose.PlayerPoses;
import com.seaz.wdmlib.render.ArmPoses;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {

    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void wdmlib$playerPose(HumanoidRenderState state, CallbackInfo callback) {
        PlayerPoses.pose((HumanoidModel<?>) (Object) this, state);
    }

    @Inject(method = "poseRightArm", at = @At("HEAD"), cancellable = true)
    private void wdmlib$poseRightArm(HumanoidRenderState state, CallbackInfo callback) {
        if (ArmPoses.apply((HumanoidModel<?>) (Object) this, state, HumanoidArm.RIGHT)) {
            callback.cancel();
        }
    }

    @Inject(method = "poseLeftArm", at = @At("HEAD"), cancellable = true)
    private void wdmlib$poseLeftArm(HumanoidRenderState state, CallbackInfo callback) {
        if (ArmPoses.apply((HumanoidModel<?>) (Object) this, state, HumanoidArm.LEFT)) {
            callback.cancel();
        }
    }
}
