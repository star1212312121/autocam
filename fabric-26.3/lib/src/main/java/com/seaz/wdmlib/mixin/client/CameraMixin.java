package com.seaz.wdmlib.mixin.client;

import com.seaz.wdmlib.client.event.ViewportEvent;
import com.seaz.wdmlib.event.EventBus;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Camera.class)
abstract class CameraMixin {

    @Shadow
    @Final
    private Quaternionf rotation;

    @Shadow
    @Final
    private Vector3f up;

    @Shadow
    @Final
    private Vector3f left;

    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    protected abstract void setRotation(float yRot, float xRot);

    @Shadow
    public abstract float getCameraEntityPartialTicks(DeltaTracker time);

    @Inject(method = "update",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Camera;alignWithEntity(F)V",
                    shift = At.Shift.AFTER))
    private void wdmlib$turn(DeltaTracker time, CallbackInfo info) {
        EventBus bus = MinecraftForge.EVENT_BUS;

        if (!bus.wants(ViewportEvent.ComputeCameraAngles.class)) {
            return;
        }

        ViewportEvent.ComputeCameraAngles event = new ViewportEvent.ComputeCameraAngles((Camera) (Object) this,
                getCameraEntityPartialTicks(time), yRot, xRot);
        bus.post(event);

        if (event.getYaw() != yRot || event.getPitch() != xRot || event.getRoll() != 0.0F) {
            setRotation(event.getYaw(), event.getPitch());
            wdmlib$roll((float) Math.toRadians(event.getRoll()));
        }
    }

    /** The game itself never tilts the head, so there is no angle for it. */
    private void wdmlib$roll(float angle) {
        rotation.rotateZ(-angle);
        rotation.transform(up.set(0.0F, 1.0F, 0.0F));
        rotation.transform(left.set(-1.0F, 0.0F, 0.0F));
    }

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void wdmlib$worldFov(float partialTick, CallbackInfoReturnable<Float> info) {
        wdmlib$changeFov(partialTick, info, true);
    }

    @Inject(method = "calculateHudFov", at = @At("RETURN"), cancellable = true)
    private void wdmlib$handFov(float partialTick, CallbackInfoReturnable<Float> info) {
        wdmlib$changeFov(partialTick, info, false);
    }

    private void wdmlib$changeFov(float partialTick, CallbackInfoReturnable<Float> info, boolean ofWorld) {
        EventBus bus = MinecraftForge.EVENT_BUS;

        if (bus.wants(ViewportEvent.ComputeFov.class)) {
            ViewportEvent.ComputeFov event = new ViewportEvent.ComputeFov((Camera) (Object) this, partialTick,
                    info.getReturnValueF(), ofWorld);
            bus.post(event);
            info.setReturnValue((float) event.getFOV());
        }
    }
}
