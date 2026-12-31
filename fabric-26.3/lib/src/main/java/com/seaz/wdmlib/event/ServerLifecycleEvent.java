package com.seaz.wdmlib.event;

import net.minecraft.server.MinecraftServer;

/** Base of the events about the server as a whole. */
public abstract class ServerLifecycleEvent extends Event {

    private final MinecraftServer server;

    protected ServerLifecycleEvent(MinecraftServer server) {
        this.server = server;
    }

    public MinecraftServer getServer() {
        return server;
    }
}
