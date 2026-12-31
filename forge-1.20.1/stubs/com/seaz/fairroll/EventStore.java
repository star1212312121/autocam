package com.seaz.fairroll;

import java.util.Map;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/**
 * Only the parts of Fair Roll that Autocam reads, so that Autocam compiles without Fair Roll.
 * Never part of the finished jar: in the game Fair Roll is optional.
 */
public final class EventStore {

    public enum Phase { IDLE, PREP, FIGHT, ENDED }

    /** One player of the event. The numbers only grow; Autocam looks at how much they grew each second. */
    public static final class Member {
        public String name;
        public int downs, deaths;
        public int caps, steals, recovers, stops;
        public int hillSeconds;
        public float dealt, taken;
    }

    public final Map<UUID, Member> members = Map.of();
    public Phase phase;

    public static EventStore of(MinecraftServer server) {
        throw new UnsupportedOperationException("compile-time stub");
    }
}
