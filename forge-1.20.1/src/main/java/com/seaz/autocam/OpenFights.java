package com.seaz.autocam;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Everybody on the server, with hits and knock-outs counted by Autocam itself. */
record OpenFights(MinecraftServer server, Set<UUID> ids) implements Fights {

    /** Knock-outs in a row that make it worth showing who ends the row. */
    private static final int ROW = 3;
    /** Who has not fought for this long is no longer on the field. */
    private static final int FIELD_TICKS = 30 * 20;

    private static final class Tally {
        final long[] totals = new long[9];
        int row;
        int lastFight;
    }

    private static final Map<UUID, Tally> TALLIES = new HashMap<>();

    static Fights of(MinecraftServer server) {
        Set<UUID> ids = new LinkedHashSet<>();

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ids.add(player.getUUID());
        }

        return new OpenFights(server, ids);
    }

    static void hurt(LivingEntity victim, DamageSource source, float amount) {
        if (!(source.getEntity() instanceof LivingEntity attacker) || attacker == victim) return;

        // A blow of 1000 on somebody with 4 health left is worth 4.
        float real = Math.min(amount, victim.getHealth());
        if (!(real > 0)) return;

        boolean duel = attacker instanceof ServerPlayer && victim instanceof ServerPlayer;
        long worth = (long) (real * 1000 * (duel ? 1 : Config.MOB_FIGHTS.get()));
        if (worth <= 0) return;

        if (attacker instanceof ServerPlayer player) fought(player).totals[DEALT] += worth;
        if (victim instanceof ServerPlayer player) fought(player).totals[TAKEN] += worth;
    }

    static void died(LivingEntity victim, DamageSource source) {
        if (!(victim instanceof ServerPlayer loser)) return;

        Tally lost = tally(loser);
        lost.totals[DEATHS]++;

        if (source.getEntity() instanceof ServerPlayer winner && winner != loser) {
            Tally won = fought(winner);
            won.totals[DOWNS]++;
            won.row++;
            if (lost.row >= ROW) won.totals[STOPS]++;
        }

        lost.row = 0;
    }

    static void forget(UUID id) {
        TALLIES.remove(id);
    }

    static void forgetAll() {
        TALLIES.clear();
    }

    private static Tally tally(ServerPlayer player) {
        return TALLIES.computeIfAbsent(player.getUUID(), id -> new Tally());
    }

    private static Tally fought(ServerPlayer player) {
        Tally tally = tally(player);
        tally.lastFight = player.serverLevel().getServer().getTickCount();
        return tally;
    }

    @Override
    public String name(UUID id) {
        return server.getPlayerList().getPlayer(id).getGameProfile().getName();
    }

    @Override
    public long[] totals(UUID id) {
        Tally tally = TALLIES.get(id);
        return tally == null ? new long[9] : tally.totals.clone();
    }

    @Override
    public boolean onField(UUID id) {
        Tally tally = TALLIES.get(id);
        return tally != null && tally.lastFight > 0 && server.getTickCount() - tally.lastFight <= FIELD_TICKS;
    }

    @Override
    public boolean plays(UUID id) {
        return false;
    }

    @Override
    public boolean running() {
        return true;
    }

    @Override
    public String phase() {
        return "OPEN";
    }

    @Override
    public boolean open() {
        return true;
    }
}
