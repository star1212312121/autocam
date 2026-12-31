package com.seaz.wdmlib.client;

import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Input;

/** The keys the player of this client holds. Never loaded on a server. */
public final class RiderInput {

    private RiderInput() {
    }

    public static Input of(LivingEntity entity) {
        return entity instanceof LocalPlayer player ? player.input.keyPresses : Input.EMPTY;
    }
}
