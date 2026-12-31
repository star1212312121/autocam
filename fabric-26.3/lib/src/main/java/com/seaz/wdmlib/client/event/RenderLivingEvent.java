package com.seaz.wdmlib.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.render.ArmPose;
import com.seaz.wdmlib.render.ArmPoses;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;

/** Only players: the state of other creatures does not say who they are. */
public abstract class RenderLivingEvent extends Event {

    private final Player player;
    private final AvatarRenderState state;
    private final float partialTick;
    private final PoseStack pose;

    protected RenderLivingEvent(Player player, AvatarRenderState state, float partialTick, PoseStack pose) {
        this.player = player;
        this.state = state;
        this.partialTick = partialTick;
        this.pose = pose;
    }

    public Player getEntity() {
        return player;
    }

    public AvatarRenderState getState() {
        return state;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public PoseStack getPoseStack() {
        return pose;
    }

    public static final class Pre extends RenderLivingEvent {

        public Pre(Player player, AvatarRenderState state, float partialTick, PoseStack pose) {
            super(player, state, partialTick, pose);
        }

        /** Instead of setting leftArmPose or rightArmPose of the model. */
        public void setArmPose(HumanoidArm arm, ArmPose armPose) {
            ArmPoses.set(getState(), arm, armPose);
        }
    }
}
