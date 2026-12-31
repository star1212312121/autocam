package com.seaz.wdmlib.event;

import net.minecraft.server.MinecraftServer;

public final class ServerStoppingEvent extends ServerLifecycleEvent {

    public ServerStoppingEvent(MinecraftServer server) {
        super(server);
    }
}
