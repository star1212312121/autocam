package com.seaz.wdmlib.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.pose.Bendable;
import com.seaz.wdmlib.pose.Joints;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerModel.class)
public abstract class PlayerModelMixin implements Bendable {

    @Shadow
    @Final
    private boolean slim;

    @Unique
    private Joints wdmlib$joints;

    @Override
    public Joints wdmlib$joints() {
        return wdmlib$joints;
    }

    @Override
    public Joints wdmlib$makeJoints() {
        PlayerModel self = (PlayerModel) (Object) this;

        if (wdmlib$joints == null && !self.leftSleeve.isEmpty()) {
            wdmlib$joints = new Joints(self, slim);
        }

        return wdmlib$joints;
    }

    @Inject(method = "translateToHand(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;"
            + "Lnet/minecraft/world/entity/HumanoidArm;Lcom/mojang/blaze3d/vertex/PoseStack;)V", at = @At("TAIL"))
    private void wdmlib$toLowerArm(AvatarRenderState state, HumanoidArm arm, PoseStack pose, CallbackInfo callback) {
        if (wdmlib$joints != null) {
            wdmlib$joints.toHand(arm == HumanoidArm.LEFT, pose);
        }
    }
}
