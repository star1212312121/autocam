package com.seaz.wdmlib.event;

import net.minecraft.server.level.ServerPlayer;

/** A player wrote something; nobody has seen it yet and it is not in the log. */
public final class ServerChatEvent extends Event {

    private final ServerPlayer player;
    private final String text;

    public ServerChatEvent(ServerPlayer player, String text) {
        this.player = player;
        this.text = text;
    }

    public ServerPlayer getPlayer() {
        return player;
    }

    public String getRawText() {
        return text;
    }
}
