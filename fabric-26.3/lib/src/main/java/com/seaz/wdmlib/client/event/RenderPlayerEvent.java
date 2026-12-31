package com.seaz.wdmlib.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.render.MultiBufferSource;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.player.Player;

/** A player is drawn; the pose is at the feet. */
public abstract class RenderPlayerEvent extends Event {

    @FunctionalInterface
    public interface Maker {
        RenderPlayerEvent make(Player player, AvatarRenderState state, float partialTick, PoseStack pose,
                               MultiBufferSource buffers);
    }

    private final Player player;
    private final AvatarRenderState state;
    private final float partialTick;
    private final PoseStack pose;
    private final MultiBufferSource buffers;

    protected RenderPlayerEvent(Player player, AvatarRenderState state, float partialTick, PoseStack pose,
                                MultiBufferSource buffers) {
        this.player = player;
        this.state = state;
        this.partialTick = partialTick;
        this.pose = pose;
        this.buffers = buffers;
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

    public MultiBufferSource getMultiBufferSource() {
        return buffers;
    }

    public int getPackedLight() {
        return state.lightCoords;
    }

    /** Canceling hides the player. */
    public static final class Pre extends RenderPlayerEvent {

        public Pre(Player player, AvatarRenderState state, float partialTick, PoseStack pose,
                   MultiBufferSource buffers) {
            super(player, state, partialTick, pose, buffers);
        }
    }

    public static final class Post extends RenderPlayerEvent {

        public Post(Player player, AvatarRenderState state, float partialTick, PoseStack pose,
                    MultiBufferSource buffers) {
            super(player, state, partialTick, pose, buffers);
        }
    }
}
