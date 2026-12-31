package com.seaz.autocam;

import java.util.*;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;

public final class Director {

    public record Params(int dwellSec, int majorDwellSec, float hysteresis, float halfLifeSec,
                         float minHeat, int freeChunks, float hopPenaltyPerChunk, int maxSwitchesPerMinute) {}

    private static final class Cell {
        float heat;
        int majorUntil;
    }

    private final Params p;
    private final float decay;

    private final HashMap<UUID, Cell> cells = new HashMap<>();
    private UUID current;
    private UUID pinTarget;
    private int currentSince;
    private final ArrayDeque<Integer> switchTimes = new ArrayDeque<>();

    public Director(Params p) {
        this.p = p;
        this.decay = (float) Math.pow(0.5, 1.0 / p.halfLifeSec);
    }

    public void add(int nowSec, UUID id, float amount, boolean major) {
        Cell c = cells.computeIfAbsent(id, k -> new Cell());
        c.heat = Math.max(0, c.heat + amount);
        if (major) c.majorUntil = Math.max(c.majorUntil, nowSec + 8);
    }

    public UUID step(int nowSec, ToIntFunction<UUID> chunkDist, Predicate<UUID> eligible) {
        return step(nowSec, chunkDist, eligible, id -> 0);
    }

    /** bonus = extra score for a candidate this second (heat of the crowd fighting around it). */
    public UUID step(int nowSec, ToIntFunction<UUID> chunkDist, Predicate<UUID> eligible, ToDoubleFunction<UUID> bonus) {
        Iterator<Map.Entry<UUID, Cell>> it = cells.entrySet().iterator();
        while (it.hasNext()) {
            Cell c = it.next().getValue();
            c.heat *= decay;
            if (c.heat < 0.01f) it.remove();
        }

        while (!switchTimes.isEmpty() && switchTimes.peekFirst() <= nowSec - 60) switchTimes.pollFirst();

        if (pinTarget != null && eligible.test(pinTarget)) {
            setCurrent(nowSec, pinTarget);
            return current;
        }

        UUID bestId = null;
        float bestEff = Float.NEGATIVE_INFINITY;
        boolean bestMajor = false;
        for (var e : cells.entrySet()) {
            UUID id = e.getKey();
            if (!eligible.test(id)) continue;
            Cell c = e.getValue();
            int dist = chunkDist.applyAsInt(id);
            float eff = c.heat + (float) bonus.applyAsDouble(id) - Math.max(0, dist - p.freeChunks) * p.hopPenaltyPerChunk;
            if (eff > bestEff) {
                bestEff = eff;
                bestId = id;
                bestMajor = c.majorUntil > nowSec;
            }
        }

        if (current == null || !eligible.test(current)) {
            if (bestId != null && bestEff >= p.minHeat) {
                setCurrent(nowSec, bestId);
            }
            return current;
        }

        if (bestId != null && !bestId.equals(current)) {
            Cell curCell = cells.get(current);
            float curEff = 0;
            if (curCell != null) {
                int curDist = chunkDist.applyAsInt(current);
                curEff = curCell.heat + (float) bonus.applyAsDouble(current) - Math.max(0, curDist - p.freeChunks) * p.hopPenaltyPerChunk;
            }

            int elapsed = nowSec - currentSince;
            boolean dwellOk = elapsed >= p.dwellSec || (bestMajor && elapsed >= p.majorDwellSec);
            boolean heatOk = bestEff > curEff * (1 + p.hysteresis) && bestEff >= p.minHeat;
            boolean capOk = switchTimes.size() < p.maxSwitchesPerMinute;

            if (dwellOk && heatOk && capOk) {
                switchTimes.addLast(nowSec);
                setCurrent(nowSec, bestId);
            }
        }

        return current;
    }

    private void setCurrent(int nowSec, UUID id) {
        if (!id.equals(current)) currentSince = nowSec;
        current = id;
    }

    public void pin(UUID id) { pinTarget = id; }
    public void release() { pinTarget = null; }
    public UUID current() { return current; }
    public UUID pinned() { return pinTarget; }

    public float heat(UUID id) {
        Cell c = cells.get(id);
        return c != null ? c.heat : 0;
    }

    public int switchesLastMinute() { return switchTimes.size(); }

    public void reset() {
        cells.clear();
        current = null;
        pinTarget = null;
        switchTimes.clear();
        currentSince = 0;
    }
}
