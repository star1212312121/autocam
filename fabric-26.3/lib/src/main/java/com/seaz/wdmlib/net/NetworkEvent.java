package com.seaz.wdmlib.net;

import java.util.concurrent.CompletableFuture;
import net.minecraft.server.level.ServerPlayer;

/** Holder for {@link Context}, named like in Forge so the message classes stay as they were. */
public final class NetworkEvent {

    private NetworkEvent() {
    }

    /** Messages are handled on the game thread already, so queued work runs at once. */
    public static final class Context {

        private final ServerPlayer sender;

        Context(ServerPlayer sender) {
            this.sender = sender;
        }

        /** Null on the client. */
        public ServerPlayer getSender() {
            return sender;
        }

        public NetworkDirection getDirection() {
            return sender == null ? NetworkDirection.PLAY_TO_CLIENT : NetworkDirection.PLAY_TO_SERVER;
        }

        public CompletableFuture<Void> enqueueWork(Runnable work) {
            work.run();
            return CompletableFuture.completedFuture(null);
        }

        public void setPacketHandled(boolean handled) {
        }
    }
}
