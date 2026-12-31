package com.seaz.wdmlib.event;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;

/** A window with slots opens or closes; only on the server. */
public abstract class PlayerContainerEvent extends PlayerEvent {

    private final AbstractContainerMenu container;

    protected PlayerContainerEvent(Player player, AbstractContainerMenu container) {
        super(player);
        this.container = container;
    }

    public AbstractContainerMenu getContainer() {
        return container;
    }

    public static final class Open extends PlayerContainerEvent {

        public Open(Player player, AbstractContainerMenu container) {
            super(player, container);
        }
    }

    /** The player still has the window, and its slots still point to what was open. */
    public static final class Close extends PlayerContainerEvent {

        public Close(Player player, AbstractContainerMenu container) {
            super(player, container);
        }
    }
}
