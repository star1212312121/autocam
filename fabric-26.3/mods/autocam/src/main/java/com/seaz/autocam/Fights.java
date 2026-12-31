package com.seaz.autocam;

import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.fabricmc.loader.api.FabricLoader;

/** Where the camera learns who is fighting: a Fair Roll event, or everybody on the server when Fair Roll is not there. */
public interface Fights {

    int DOWNS = 0, DEATHS = 1, CAPS = 2, STEALS = 3, RECOVERS = 4, STOPS = 5, HILL = 6, DEALT = 7, TAKEN = 8;

    boolean FAIR_ROLL = FabricLoader.getInstance().isModLoaded("fairroll");

    static Fights of(MinecraftServer server) {
        return FAIR_ROLL ? FairRollFights.of(server) : OpenFights.of(server);
    }

    /** Everybody the camera may film. */
    Set<UUID> ids();

    String name(UUID id);

    /** Totals in the order above, damage times 1000. They only grow; the camera looks at how much they grew each second. */
    long[] totals(UUID id);

    /** Counts for the size of the event and for the picture of the whole field. */
    boolean onField(UUID id);

    /** An account that plays itself is never driven as the camera. */
    boolean plays(UUID id);

    boolean running();

    String phase();

    /** True without an event: there is no end, so the camera always has somebody to show and the log stays short. */
    boolean open();
}
