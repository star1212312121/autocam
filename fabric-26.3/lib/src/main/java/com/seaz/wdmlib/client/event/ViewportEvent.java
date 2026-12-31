package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import net.minecraft.client.Camera;

/** Lets code turn or zoom the view of one frame. */
public abstract class ViewportEvent extends Event {

    private final Camera camera;
    private final double partialTick;

    private ViewportEvent(Camera camera, double partialTick) {
        this.camera = camera;
        this.partialTick = partialTick;
    }

    public Camera getCamera() {
        return camera;
    }

    public double getPartialTick() {
        return partialTick;
    }

    /** Angles in degrees. The camera has been put in its place already. */
    public static final class ComputeCameraAngles extends ViewportEvent {

        private float yaw;
        private float pitch;
        private float roll;

        public ComputeCameraAngles(Camera camera, double partialTick, float yaw, float pitch) {
            super(camera, partialTick);
            this.yaw = yaw;
            this.pitch = pitch;
        }

        public float getYaw() {
            return yaw;
        }

        public void setYaw(float yaw) {
            this.yaw = yaw;
        }

        public float getPitch() {
            return pitch;
        }

        public void setPitch(float pitch) {
            this.pitch = pitch;
        }

        public float getRoll() {
            return roll;
        }

        public void setRoll(float roll) {
            this.roll = roll;
        }
    }

    /** Field of view in degrees, of the world or of the hands. */
    public static final class ComputeFov extends ViewportEvent {

        private final boolean ofWorld;
        private double fov;

        public ComputeFov(Camera camera, double partialTick, double fov, boolean ofWorld) {
            super(camera, partialTick);
            this.fov = fov;
            this.ofWorld = ofWorld;
        }

        public double getFOV() {
            return fov;
        }

        public void setFOV(double fov) {
            this.fov = fov;
        }

        /** False for the hands, whose view does not follow the setting. */
        public boolean usedConfiguredFov() {
            return ofWorld;
        }
    }
}
