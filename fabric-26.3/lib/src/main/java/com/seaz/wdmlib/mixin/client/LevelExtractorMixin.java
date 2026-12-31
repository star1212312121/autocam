package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.ClientEvents;
import net.minecraft.client.Camera;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.extract.LevelExtractor;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelExtractor.class)
public abstract class LevelExtractorMixin {

    /** Mods that move an entity for one frame have to do it before the game writes down where everything is. */
    @Inject(method = "extractVisibleEntities", at = @At("HEAD"))
    private void wdmlib$beforeEntities(Camera camera, Frustum frustum, DeltaTracker delta, LevelRenderState state,
                                       CallbackInfo callback) {
        ClientEvents.beforeEntities(state);
    }

    /** The game leaves the own player out while the camera is somebody else. Forge draws them, and so do we. */
    @WrapOperation(method = "extractVisibleEntities", constant = @Constant(classValue = LocalPlayer.class))
    private boolean wdmlib$drawOwnPlayer(Object entity, Operation<Boolean> original) {
        return original.call(entity) && ((LocalPlayer) entity).isSpectator();
    }
}
