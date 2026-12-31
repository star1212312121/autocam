package com.seaz.wdmlib.mixin.client;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.render.WorldDraw;
import net.minecraft.client.gui.render.pip.GuiEntityRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(GuiEntityRenderer.class)
abstract class GuiEntityRendererMixin {

    @WrapMethod(method = "renderToTexture(Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;"
            + "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;)V")
    private void wdmlib$inScreen(GuiEntityRenderState state, PoseStack pose, SubmitNodeCollector collector,
                                 Operation<Void> original) {
        WorldDraw.setInScreen(true);

        try {
            original.call(state, pose, collector);
        } finally {
            WorldDraw.setInScreen(false);
        }
    }
}
