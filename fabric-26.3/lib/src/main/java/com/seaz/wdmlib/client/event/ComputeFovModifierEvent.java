package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import net.minecraft.world.entity.player.Player;

/** How much speed, bows and the like widen or narrow the view; 1 changes nothing. Asked every tick. */
public final class ComputeFovModifierEvent extends Event {

    private final Player player;
    private final float fovModifier;
    private float newFovModifier;

    public ComputeFovModifierEvent(Player player, float fovModifier) {
        this.player = player;
        this.fovModifier = fovModifier;
        newFovModifier = fovModifier;
    }

    public Player getPlayer() {
        return player;
    }

    public float getFovModifier() {
        return fovModifier;
    }

    public float getNewFovModifier() {
        return newFovModifier;
    }

    public void setNewFovModifier(float newFovModifier) {
        this.newFovModifier = newFovModifier;
    }
}
