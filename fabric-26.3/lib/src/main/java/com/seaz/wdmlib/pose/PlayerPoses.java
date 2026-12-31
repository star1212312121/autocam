package com.seaz.wdmlib.pose;

import com.seaz.wdmlib.pose.KeyframePose.Axis;
import com.seaz.wdmlib.pose.KeyframePose.Part;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.Entity;

/** Plays {@link KeyframePose}s on players, fading from one to the next. Only what this client sees. */
public final class PlayerPoses {

    private static final RenderStateDataKey<Frame> KEY = RenderStateDataKey.create(() -> "wdmlib player pose");
    private static final Easing FADE = Easing.named("inOutSine");
    private static final Map<UUID, Player> PLAYERS = new HashMap<>();

    /** The animation of one player and the one before it while that fades out. */
    private static final class Player {

        private KeyframePose.Playing now;
        private KeyframePose.Playing before;
        private int fadeTicks;
        private int fadeLength;

        void tick() {
            if (now != null) {
                now.tick();
            }

            if (before != null) {
                before.tick();
            }

            fadeTicks++;
        }

        boolean isOver() {
            return (now == null || now.isEnded()) && fadeTicks > fadeLength;
        }

        float value(Part part, Axis axis, float partialTick, float current) {
            float wanted = now == null ? current : now.value(part, axis, partialTick, current);
            float progress = fadeLength <= 0 ? 1.0F : (fadeTicks + partialTick) / fadeLength;

            if (progress >= 1.0F) {
                return wanted;
            }

            float from = before == null ? current : before.value(part, axis, partialTick, current);
            return from + (wanted - from) * FADE.at(progress);
        }
    }

    private record Frame(Player player, float partialTick) {
    }

    private PlayerPoses() {
    }

    /** Starts a pose, or ends it when it is null. */
    public static void play(UUID player, KeyframePose pose, int fadeTicks) {
        Player playing = PLAYERS.computeIfAbsent(player, one -> new Player());
        playing.before = playing.now;
        playing.now = pose == null ? null : pose.new Playing();
        playing.fadeTicks = 0;
        playing.fadeLength = fadeTicks;
    }

    public static void tick(ClientLevel level) {
        if (level == null) {
            PLAYERS.clear();
            return;
        }

        PLAYERS.values().forEach(Player::tick);
        PLAYERS.entrySet().removeIf(one -> one.getValue().isOver() || level.getPlayerByUUID(one.getKey()) == null);
    }

    /** Called while the state of a player is filled. */
    public static void extract(Entity entity, HumanoidRenderState state, float partialTick) {
        Player playing = PLAYERS.isEmpty() ? null : PLAYERS.get(entity.getUUID());
        state.setData(KEY, playing == null ? null : new Frame(playing, partialTick));
    }

    /** Called when a model has its usual pose. */
    public static void pose(HumanoidModel<?> model, HumanoidRenderState state) {
        Bendable bendable = model instanceof Bendable found ? found : null;

        if (bendable != null && bendable.wdmlib$joints() != null) {
            bendable.wdmlib$joints().straight();
        }

        Frame frame = state.getData(KEY);

        if (frame == null) {
            return;
        }

        Joints joints = bendable == null ? null : bendable.wdmlib$makeJoints();
        apply(frame, joints, Part.HEAD, model.head);
        apply(frame, joints, Part.TORSO, model.body);
        apply(frame, joints, Part.RIGHT_ARM, model.rightArm);
        apply(frame, joints, Part.LEFT_ARM, model.leftArm);
        apply(frame, joints, Part.RIGHT_LEG, model.rightLeg);
        apply(frame, joints, Part.LEFT_LEG, model.leftLeg);
    }

    private static void apply(Frame frame, Joints joints, Part part, ModelPart model) {
        model.x = value(frame, part, Axis.X, model.x);
        model.y = value(frame, part, Axis.Y, model.y);
        model.z = value(frame, part, Axis.Z, model.z);
        model.xRot = value(frame, part, Axis.PITCH, around(model.xRot));
        model.yRot = value(frame, part, Axis.YAW, around(model.yRot));
        model.zRot = value(frame, part, Axis.ROLL, around(model.zRot));
        float bend = value(frame, part, Axis.BEND, 0.0F);

        if (joints != null) {
            joints.bend(part, bend);
        } else if (part != Part.TORSO) {
            // no joints: straight to where the bent one would end
            model.xRot += bend / 2.0F;
        }
    }

    private static float value(Frame frame, Part part, Axis axis, float current) {
        return frame.player().value(part, axis, frame.partialTick(), current);
    }

    private static float around(float angle) {
        return (float) Math.IEEEremainder(angle, 2.0 * Math.PI);
    }
}
