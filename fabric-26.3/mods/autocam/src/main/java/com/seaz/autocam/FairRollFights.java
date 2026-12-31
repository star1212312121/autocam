package com.seaz.autocam;

import com.seaz.fairroll.EventStore;
import com.seaz.fairroll.Pause;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;

/** The members of the running Fair Roll event. The only class that knows Fair Roll; never loaded without it. */
record FairRollFights(EventStore store) implements Fights {

    static Fights of(MinecraftServer server) {
        return new FairRollFights(EventStore.of(server));
    }

    @Override
    public Set<UUID> ids() {
        return store.members.keySet();
    }

    @Override
    public String name(UUID id) {
        return store.members.get(id).name;
    }

    @Override
    public long[] totals(UUID id) {
        EventStore.Member m = store.members.get(id);
        return new long[] {
                m.downs, m.deaths, m.caps, m.steals, m.recovers, m.stops, m.hillSeconds,
                (long) (m.dealt * 1000), (long) (m.taken * 1000)
        };
    }

    @Override
    public boolean onField(UUID id) {
        return true;
    }

    @Override
    public boolean plays(UUID id) {
        return store.members.containsKey(id);
    }

    @Override
    public boolean running() {
        return store.phase == EventStore.Phase.FIGHT && !Pause.on(store);
    }

    @Override
    public String phase() {
        return store.phase.name();
    }

    @Override
    public boolean open() {
        return false;
    }
}
