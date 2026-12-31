package com.seaz.wdmlib.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;

/** Something drawn on players, called like a render layer of 1.20.1. */
public abstract class PlayerLayer extends RenderLayer<AvatarRenderState, PlayerModel> {

    protected PlayerLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
        super(parent);
    }

    public static void register(Function<RenderLayerParent<AvatarRenderState, PlayerModel>, PlayerLayer> maker) {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> avatar) {
                helper.register(maker.apply(avatar));
            }
        });
    }

    public abstract void render(PoseStack pose, MultiBufferSource buffers, int light, AbstractClientPlayer player,
                                float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                                float headYaw, float headPitch);

    @Override
    public final void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state,
                             float yRot, float xRot) {
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.level == null || !(minecraft.level.getEntity(state.id) instanceof AbstractClientPlayer player)) {
            return;
        }

        MultiBufferSource buffers = new MultiBufferSource(collector);
        render(pose, buffers, light, player, state.walkAnimationPos, state.walkAnimationSpeed,
                minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true), state.ageInTicks, yRot, xRot);
        buffers.endBatch();
    }
}
