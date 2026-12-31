package com.seaz.wdmlib.event;

import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;

/** Experience of a player. */
public abstract class PlayerXpEvent extends PlayerEvent {

    protected PlayerXpEvent(Player player) {
        super(player);
    }

    /** A player stands on an orb. Canceled: it stays where it is. */
    public static final class PickupXp extends PlayerXpEvent {

        private final ExperienceOrb orb;

        public PickupXp(Player player, ExperienceOrb orb) {
            super(player);
            this.orb = orb;
        }

        public ExperienceOrb getOrb() {
            return orb;
        }
    }
}
