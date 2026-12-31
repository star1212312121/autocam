package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.RenderNameTagEvent;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {

    @Inject(method = "extractNameTags(Lnet/minecraft/world/entity/Entity;"
            + "Lnet/minecraft/client/renderer/entity/state/EntityRenderState;FDD)V", at = @At("TAIL"))
    private void wdmlib$nameTag(Entity entity, EntityRenderState state, float partialTick, double nameDistance,
                                double belowNameDistance, CallbackInfo callback) {
        if (!MinecraftForge.EVENT_BUS.wants(RenderNameTagEvent.class)) {
            return;
        }

        RenderNameTagEvent event = new RenderNameTagEvent(entity,
                state.nameTag == null ? entity.getDisplayName() : state.nameTag, partialTick);
        MinecraftForge.EVENT_BUS.post(event);

        if (event.getResult() == Event.Result.DENY) {
            state.nameTag = null;
            state.scoreText = null;
        } else if (event.getResult() == Event.Result.ALLOW || state.nameTag != null) {
            state.nameTag = event.getContent();
            state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0,
                    entity.getYRot(partialTick));
        }
    }
}
