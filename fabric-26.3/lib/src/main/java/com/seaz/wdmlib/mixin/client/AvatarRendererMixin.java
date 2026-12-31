package com.seaz.wdmlib.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.client.event.RenderArmEvent;
import com.seaz.wdmlib.pose.PlayerPoses;
import com.seaz.wdmlib.render.ArmPoses;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AvatarRenderer.class)
public abstract class AvatarRendererMixin {

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;"
            + "Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void wdmlib$itemArmPoses(Avatar avatar, AvatarRenderState state, float partialTick, CallbackInfo callback) {
        ArmPoses.fromItems(avatar, state);
        PlayerPoses.extract(avatar, state, partialTick);
    }

    @Inject(method = "renderRightHand", at = @At("HEAD"), cancellable = true)
    private void wdmlib$rightArm(PoseStack pose, SubmitNodeCollector collector, int light, Identifier skin,
                                 boolean sleeve, CallbackInfo callback) {
        if (RenderArmEvent.canceled(pose, collector, light, HumanoidArm.RIGHT)) {
            callback.cancel();
        }
    }

    @Inject(method = "renderLeftHand", at = @At("HEAD"), cancellable = true)
    private void wdmlib$leftArm(PoseStack pose, SubmitNodeCollector collector, int light, Identifier skin,
                                boolean sleeve, CallbackInfo callback) {
        if (RenderArmEvent.canceled(pose, collector, light, HumanoidArm.LEFT)) {
            callback.cancel();
        }
    }
}
