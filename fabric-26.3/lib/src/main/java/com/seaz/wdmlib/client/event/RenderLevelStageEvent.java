package com.seaz.wdmlib.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.render.MultiBufferSource;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import org.joml.Matrix4f;

/**
 * Drawing in the world. 26.3 sorts what is drawn by itself, so the stages only keep their order: AFTER_SKY comes before
 * the game looks where entities are, the middle ones after it, and AFTER_LEVEL when the picture is finished and nothing can be added.
 * The pose is at the camera.
 */
public final class RenderLevelStageEvent extends Event {

    public enum Stage {
        AFTER_SKY, AFTER_ENTITIES, AFTER_BLOCK_ENTITIES, AFTER_TRANSLUCENT_BLOCKS, AFTER_PARTICLES, AFTER_LEVEL
    }

    private final Stage stage;
    private final CameraRenderState camera;
    private final float partialTick;
    private final PoseStack pose = new PoseStack();
    private final MultiBufferSource buffers;

    public RenderLevelStageEvent(Stage stage, CameraRenderState camera, float partialTick, MultiBufferSource buffers) {
        this.stage = stage;
        this.camera = camera;
        this.partialTick = partialTick;
        this.buffers = buffers;
    }

    public Stage getStage() {
        return stage;
    }

    public PoseStack getPoseStack() {
        return pose;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public Camera getCamera() {
        return Minecraft.getInstance().gameRenderer.mainCamera();
    }

    public Frustum getFrustum() {
        return camera.cullFrustum;
    }

    public Matrix4f getProjectionMatrix() {
        return camera.projectionMatrix;
    }

    /** Null in AFTER_SKY and AFTER_LEVEL. */
    public MultiBufferSource getMultiBufferSource() {
        return buffers;
    }
}
