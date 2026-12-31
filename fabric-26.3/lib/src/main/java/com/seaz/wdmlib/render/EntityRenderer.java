package com.seaz.wdmlib.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;

/** Draws an entity, called like a renderer of 1.20.1. */
public abstract class EntityRenderer<T extends Entity>
        extends net.minecraft.client.renderer.entity.EntityRenderer<T, EntityRenderer.State<T>> {

    public static final class State<T> extends EntityRenderState {
        private T entity;
        private float partialTick;
    }

    protected EntityRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    /** The name above it is drawn on its own. */
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
    }

    public abstract Identifier getTextureLocation(T entity);

    @Override
    public State<T> createRenderState() {
        return new State<>();
    }

    @Override
    public void extractRenderState(T entity, State<T> state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entity = entity;
        state.partialTick = partialTick;
    }

    @Override
    public void submit(State<T> state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        MultiBufferSource buffers = new MultiBufferSource(collector);
        render(state.entity, state.entity.getYRot(state.partialTick), state.partialTick, pose, buffers,
                state.lightCoords);
        buffers.endBatch();
        super.submit(state, pose, collector, camera);
    }
}
