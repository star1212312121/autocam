package com.seaz.wdmlib.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

/** Draws a block entity, called like a renderer of 1.20.1. */
public interface BlockEntityRenderer<T extends BlockEntity>
        extends net.minecraft.client.renderer.blockentity.BlockEntityRenderer<T, BlockEntityRenderer.State<T>> {

    final class State<T> extends BlockEntityRenderState {
        private T blockEntity;
        private float partialTick;
    }

    void render(T blockEntity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay);

    @Override
    default State<T> createRenderState() {
        return new State<>();
    }

    @Override
    default void extractRenderState(T blockEntity, State<T> state, float partialTick, Vec3 camera,
                                    ModelFeatureRenderer.CrumblingOverlay breaking) {
        net.minecraft.client.renderer.blockentity.BlockEntityRenderer.super.extractRenderState(blockEntity, state,
                partialTick, camera, breaking);
        state.blockEntity = blockEntity;
        state.partialTick = partialTick;
    }

    @Override
    default void submit(State<T> state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        MultiBufferSource buffers = new MultiBufferSource(collector);
        render(state.blockEntity, state.partialTick, pose, buffers, state.lightCoords, OverlayTexture.NO_OVERLAY);
        buffers.endBatch();
    }
}
