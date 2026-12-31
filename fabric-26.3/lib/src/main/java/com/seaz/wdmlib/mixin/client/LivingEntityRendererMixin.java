package com.seaz.wdmlib.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.client.event.RenderLivingEvent;
import com.seaz.wdmlib.client.event.RenderPlayerEvent;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.render.MultiBufferSource;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {

    @Unique
    private static final String SUBMIT = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V";

    @Inject(method = SUBMIT, at = @At("HEAD"))
    private void wdmlib$beforePlayer(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                     CameraRenderState camera, CallbackInfo callback) {
        if (MinecraftForge.EVENT_BUS.wants(RenderLivingEvent.Pre.class) && Minecraft.getInstance().level != null
                && state instanceof AvatarRenderState avatar
                && Minecraft.getInstance().level.getEntity(avatar.id) instanceof Player player) {
            float partialTick = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(true);
            MinecraftForge.EVENT_BUS.post(new RenderLivingEvent.Pre(player, avatar, partialTick, pose));
        }
    }

    /** Around everything, as in 1.20.1: these two also come when a mod such as Epic Fight draws the body itself. */
    @WrapMethod(method = SUBMIT)
    private void wdmlib$aroundPlayer(LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                     CameraRenderState camera, Operation<Void> original) {
        if (wdmlib$post(RenderPlayerEvent.Pre.class, RenderPlayerEvent.Pre::new, state, pose, collector)) {
            return;
        }

        original.call(state, pose, collector, camera);
        wdmlib$post(RenderPlayerEvent.Post.class, RenderPlayerEvent.Post::new, state, pose, collector);
    }

    @Unique
    private static boolean wdmlib$post(Class<? extends Event> kind, RenderPlayerEvent.Maker maker,
                                       LivingEntityRenderState state, PoseStack pose, SubmitNodeCollector collector) {
        Minecraft minecraft = Minecraft.getInstance();

        if (!MinecraftForge.EVENT_BUS.wants(kind) || minecraft.level == null
                || !(state instanceof AvatarRenderState avatar)
                || !(minecraft.level.getEntity(avatar.id) instanceof Player player)) {
            return false;
        }

        MultiBufferSource buffers = new MultiBufferSource(collector);
        float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(true);
        boolean canceled = MinecraftForge.EVENT_BUS.post(maker.make(player, avatar, partialTick, pose, buffers));
        buffers.endBatch();
        return canceled;
    }
}
