package com.seaz.wdmlib.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.render.MultiBufferSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.entity.HumanoidArm;

/** The bare arm of the own player in the first person, before the game draws it; canceling leaves it out. */
public final class RenderArmEvent extends Event {

    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int packedLight;
    private final AbstractClientPlayer player;
    private final HumanoidArm arm;

    public RenderArmEvent(PoseStack pose, MultiBufferSource buffers, int packedLight, AbstractClientPlayer player,
                          HumanoidArm arm) {
        this.pose = pose;
        this.buffers = buffers;
        this.packedLight = packedLight;
        this.player = player;
        this.arm = arm;
    }

    public static boolean canceled(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidArm arm) {
        AbstractClientPlayer player = Minecraft.getInstance().player;

        if (player == null || !MinecraftForge.EVENT_BUS.wants(RenderArmEvent.class)) {
            return false;
        }

        MultiBufferSource buffers = new MultiBufferSource(collector);
        boolean canceled = MinecraftForge.EVENT_BUS.post(new RenderArmEvent(pose, buffers, light, player, arm));
        buffers.endBatch();
        return canceled;
    }

    public PoseStack getPoseStack() {
        return pose;
    }

    public MultiBufferSource getMultiBufferSource() {
        return buffers;
    }

    public int getPackedLight() {
        return packedLight;
    }

    public AbstractClientPlayer getPlayer() {
        return player;
    }

    public HumanoidArm getArm() {
        return arm;
    }
}
