package com.seaz.wdmlib.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.client.event.RenderHandEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.render.MultiBufferSource;
import com.seaz.wdmlib.render.WorldDraw;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsMixin {

    @Inject(method = "submitHandsWithItems", at = @At("HEAD"))
    private void wdmlib$hands(float partialTick, PoseStack pose, SubmitNodeCollector collector, PlayerRenderState player,
                              FirstPersonHandsAndItemsRenderState state, CallbackInfo callback) {
        WorldDraw.beginHands(pose);
    }

    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void wdmlib$hand(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float partialTick,
                             float pitch, InteractionHand hand, float swing, ItemStack stack, float equip,
                             PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo callback) {
        if (!MinecraftForge.EVENT_BUS.wants(RenderHandEvent.class)) {
            return;
        }

        MultiBufferSource buffers = new MultiBufferSource(collector);

        if (MinecraftForge.EVENT_BUS.post(
                new RenderHandEvent(hand, pose, buffers, light, partialTick, pitch, swing, equip, stack))) {
            callback.cancel();
        }

        buffers.endBatch();
    }
}
