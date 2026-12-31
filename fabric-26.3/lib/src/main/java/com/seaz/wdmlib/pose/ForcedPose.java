package com.seaz.wdmlib.pose;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

/** A pose a player keeps whatever the keys say, as Forge's setForcedPose. It is not sent: set it on both sides. */
public final class ForcedPose {

    /** What the players' mixin adds. */
    public interface Holder {

        void wdmlib$setForcedPose(@Nullable Pose pose);

        @Nullable
        Pose wdmlib$getForcedPose();
    }

    private ForcedPose() {
    }

    /** null lets the player go. */
    public static void set(Player player, @Nullable Pose pose) {
        ((Holder) player).wdmlib$setForcedPose(pose);
    }

    @Nullable
    public static Pose get(Player player) {
        return ((Holder) player).wdmlib$getForcedPose();
    }
}
