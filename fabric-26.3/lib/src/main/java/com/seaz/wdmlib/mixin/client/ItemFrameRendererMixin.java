package com.seaz.wdmlib.mixin.client;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.client.event.RenderItemInFrameEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.render.MultiBufferSource;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.decoration.ItemFrame;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemFrameRenderer.class)
public abstract class ItemFrameRendererMixin {

    @Unique
    private static final RenderStateDataKey<ItemFrame> WDMLIB$FRAME = RenderStateDataKey.create(() -> "wdmlib frame");

    /** The game has made the pose this much smaller already. */
    @Unique
    private static final float WDMLIB$FULL_SIZE = 2.0F;

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/decoration/ItemFrame;"
            + "Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;F)V", at = @At("TAIL"))
    private void wdmlib$rememberFrame(ItemFrame frame, ItemFrameRenderState state, float partialTick,
                                      CallbackInfo callback) {
        state.setData(WDMLIB$FRAME, MinecraftForge.EVENT_BUS.wants(RenderItemInFrameEvent.class) ? frame : null);
    }

    @WrapOperation(method = "submit(Lnet/minecraft/client/renderer/entity/state/ItemFrameRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;"
            + "Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit("
                    + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void wdmlib$itemInFrame(ItemStackRenderState item, PoseStack pose, SubmitNodeCollector collector,
                                    int light, int overlay, int outline, Operation<Void> original,
                                    @Local(argsOnly = true) ItemFrameRenderState state) {
        ItemFrame frame = state.getData(WDMLIB$FRAME);

        if (frame != null) {
            MultiBufferSource buffers = new MultiBufferSource(collector);
            RenderItemInFrameEvent event = new RenderItemInFrameEvent(frame.getItem(), frame, pose, buffers,
                    state.lightCoords);
            pose.pushPose();
            pose.scale(WDMLIB$FULL_SIZE, WDMLIB$FULL_SIZE, WDMLIB$FULL_SIZE);
            MinecraftForge.EVENT_BUS.post(event);
            pose.popPose();
            buffers.endBatch();

            if (event.isCanceled()) {
                return;
            }
        }

        original.call(item, pose, collector, light, overlay, outline);
    }
}
