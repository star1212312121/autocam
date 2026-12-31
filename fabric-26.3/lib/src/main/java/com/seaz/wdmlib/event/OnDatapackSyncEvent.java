package com.seaz.wdmlib.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.jspecify.annotations.Nullable;

/** The clients need what the data packs say: one player who just joined, or everybody after a reload. */
public final class OnDatapackSyncEvent extends Event {

    private final PlayerList playerList;
    private final @Nullable ServerPlayer player;

    public OnDatapackSyncEvent(PlayerList playerList, @Nullable ServerPlayer player) {
        this.playerList = playerList;
        this.player = player;
    }

    public PlayerList getPlayerList() {
        return playerList;
    }

    /** The player who joined; null means everybody. */
    public @Nullable ServerPlayer getPlayer() {
        return player;
    }
}
