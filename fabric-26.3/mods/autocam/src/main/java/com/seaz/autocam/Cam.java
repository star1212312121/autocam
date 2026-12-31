package com.seaz.autocam;

import java.util.List;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

import java.nio.file.Path;
import java.util.*;
import java.util.function.LongSupplier;

public final class Cam {
    private Cam() {}

    public static LongSupplier clock = System::currentTimeMillis;

    private static Director director;
    private static final HashMap<UUID, long[]> snapshot = new HashMap<>();

    private static UUID currentTarget;
    private static boolean logStarted;
    private static boolean wasActive;
    private static int nowSec;
    private static boolean warnedMember;
    private static UUID cineCamera;
    /** id -> {valid until second, score}: 1 = a down, 2 = streak / streak stop, 3 = objective. */
    private static final HashMap<UUID, int[]> highlights = new HashMap<>();
    private static final HashMap<UUID, Integer> lastDown = new HashMap<>();
    private static int lastHero = -1000, overviewUntil, overviewEnd = -100000;
    private static boolean bigNow;
    private static final double CROWD_SQR = 14 * 14, FRONT_SQR = 32 * 32;
    private static final double FAR_SQR = 40 * 40;
    private static final double ONE_FIGHT_SQR = 96 * 96;
    /** Without an event: how many chunks beyond the free ones cost anything, so that no fight is too far away. */
    private static final int OPEN_CHUNKS = 2;

    public static void second(MinecraftServer server) {
        if (!Config.ENABLED.get()) {
            stopCine(server);
            if (logStarted) { CamLog.stop(); logStarted = false; }
            if (wasActive) { wasActive = false; resetState(); }
            return;
        }

        List<? extends String> accountNames = Config.ACCOUNTS.get();
        if (accountNames.isEmpty()) return;

        ServerPlayer camera = findCamera(server, accountNames);
        if (camera == null) {
            // What happened meanwhile must not count as one huge second when the camera comes back.
            snapshot.clear();
            return;
        }

        Fights fights = Fights.of(server);
        if (fights.plays(camera.getUUID())) {
            if (!warnedMember) {
                AutocamMod.LOG.warn("autocam: camera account {} is an event member — skipping", camera.getGameProfile().name());
                warnedMember = true;
            }
            return;
        }
        warnedMember = false;

        if (camera.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
            camera.setGameMode(GameType.SPECTATOR);
        }

        boolean active = fights.running();
        if (!active) {
            stopCine(server);
            if (wasActive) {
                CamLog.emit("phase", fights.phase(), null, 0, 0);
                resetState();
            }
            wasActive = false;
            return;
        }

        if (!wasActive) {
            ensureLog(server);
            ensureDirector();
            CamLog.emit("phase", fights.phase(), null, 0, 0);
            nowSec = 0;
        }
        wasActive = true;
        nowSec++;

        UUID cameraId = camera.getUUID();
        boolean objective = false;
        for (UUID id : fights.ids()) {
            if (id.equals(cameraId)) continue;

            long[] prev = snapshot.get(id);
            long[] cur = fights.totals(id);
            if (prev == null) { snapshot.put(id, cur); continue; }

            if (Arrays.equals(prev, cur)) continue;

            float dDealt = delta(cur, prev, Fights.DEALT) / 1000f;
            float dTaken = delta(cur, prev, Fights.TAKEN) / 1000f;
            int dDowns = (int) delta(cur, prev, Fights.DOWNS);
            int dDeaths = (int) delta(cur, prev, Fights.DEATHS);
            int dCaps = (int) delta(cur, prev, Fights.CAPS);
            int dSteals = (int) delta(cur, prev, Fights.STEALS);
            int dRecovers = (int) delta(cur, prev, Fights.RECOVERS);
            int dStops = (int) delta(cur, prev, Fights.STOPS);
            int dHill = (int) delta(cur, prev, Fights.HILL);
            String name = fights.name(id);

            snapshot.put(id, cur);

            float wDmg = (float) (dDealt * Config.W_DAMAGE.get() + dTaken * Config.W_TAKEN.get());
            if (wDmg > 0) director.add(nowSec, id, wDmg, false);
            if (dDowns > 0) {
                director.add(nowSec, id, (float) (dDowns * Config.W_DOWN.get()), true);
                CamLog.emit("down", name, null, dDowns, 0);
            }
            if (dDeaths > 0) CamLog.emit("death", name, null, dDeaths, 0);
            if (dCaps > 0) {
                director.add(nowSec, id, (float) (dCaps * Config.W_OBJ.get()), true);
                CamLog.emit("obj", name, "caps", dCaps, 0);
            }
            if (dSteals + dRecovers > 0) {
                director.add(nowSec, id, (float) ((dSteals + dRecovers) * Config.W_STEAL.get()), true);
                CamLog.emit("obj", name, "steal", dSteals + dRecovers, 0);
            }
            int score = 0;
            String kind = null;
            if (dCaps + dSteals + dRecovers > 0) {
                score = 3;
                kind = dCaps > 0 ? "cap" : "steal";
            } else if (dDowns > 0) {
                Integer last = lastDown.get(id);
                boolean streak = dDowns >= 2 || (last != null && nowSec - last <= 6);
                score = streak ? 2 : 1;
                kind = streak ? "streak" : "down";
            } else if (dStops > 0) {
                score = 2;
                kind = "stop";
            }
            if (dDowns > 0) lastDown.put(id, nowSec);
            if (score > 0) {
                int[] old = highlights.get(id);
                if (old == null || old[0] < nowSec || old[1] <= score) highlights.put(id, new int[] {nowSec + 4, score});
                if (score >= 2) CamLog.emit("highlight", name, kind, score, 0);
                if (score >= 3) objective = true;
            }
            if (dStops > 0) director.add(nowSec, id, (float) (dStops * Config.W_STREAK.get()), false);
            if (dHill > 0) director.add(nowSec, id, (float) (dHill * Config.W_HILL.get()), false);
            if (!fights.open() && (dDealt > 0 || dTaken > 0)) CamLog.emit("damage", name, null, dDealt, dTaken);
        }
        snapshot.keySet().retainAll(fights.ids());

        lastDown.keySet().retainAll(fights.ids());
        final int now = nowSec;
        highlights.values().removeIf(h -> h[0] < now);

        ArrayList<ServerPlayer> field = new ArrayList<>();
        for (UUID id : fights.ids()) {
            if (fights.onField(id) && eligible(server, fights, id, cameraId)) field.add(server.getPlayerList().getPlayer(id));
        }
        int bigAt = Config.BIG_PLAYERS.get();
        boolean big = bigAt > 0 && field.size() >= bigAt;
        bigNow = big;
        // Big events: a fighter scores higher when the people around him are fighting too,
        // so the camera goes to the hottest brawl instead of one strong loner.
        HashMap<UUID, Float> crowd = new HashMap<>();
        if (big) crowdHeat(field, crowd);

        UUID chosen = director.step(nowSec,
                id -> fights.open() ? openDist(camera, server, id) : chunkDist(camera, server, id),
                id -> eligible(server, fights, id, cameraId),
                id -> crowd.getOrDefault(id, 0f));

        if (fights.open() && gone(server, chosen)) chosen = anybody(server, fights, cameraId);

        if (chosen != null && !chosen.equals(currentTarget)) {
            ServerPlayer target = server.getPlayerList().getPlayer(chosen);
            if (target != null) {
                CamLog.emit("cam", target.getGameProfile().name(), "switch", director.heat(chosen), 0);
            }
            currentTarget = chosen;
        }

        boolean cine = Config.CINEMATIC.get() && Net.CLIENTS.contains(cameraId);
        if (!cine) stopCine(server);
        ServerPlayer target = currentTarget == null ? null : server.getPlayerList().getPlayer(currentTarget);

        // Without an event the server can have many fights far apart: only the one on screen makes the picture.
        if (fights.open() && target != null) {
            field.removeIf(p -> p.level() != target.level() || p.distanceToSqr(target) > ONE_FIGHT_SQR);
            big = big && field.size() >= bigAt;
            bigNow = big;
        }

        // Highlight close-up: every down in a small event, only streaks and objectives in a big one.
        boolean hero = false;
        int[] hl = target == null ? null : highlights.get(currentTarget);
        if (hl != null && hl[1] >= (big ? 2 : 1) && nowSec - lastHero >= (big ? Config.HIGHLIGHT_GAP.get() : 5)) {
            hero = true;
            lastHero = nowSec;
            highlights.remove(currentTarget);
        }

        // Whole-field overview: opens the fight, then comes back between highlights.
        int every = Config.OVERVIEW_EVERY.get();
        if (cine && big && every > 0 && Net.version(cameraId) >= 2 && !field.isEmpty()) {
            if (overviewUntil > nowSec) {
                if (objective || hero) overviewUntil = nowSec;
            } else if (!objective && !hero) {
                int gap = multiFront(field, crowd) ? Math.max(15, every / 3) : every;
                if (nowSec - overviewEnd >= gap) overviewUntil = nowSec + Config.OVERVIEW_SECONDS.get();
            }
        } else {
            overviewUntil = 0;
        }
        if (overviewUntil > nowSec) {
            overviewEnd = overviewUntil;
            ServerLevel level = (target != null ? target : field.get(0)).level();
            double[] f = fieldOf(field, level);
            if (camera.getCamera() != camera) camera.setCamera(camera);
            if (camera.level() != level || camera.distanceToSqr(f[0], f[1] + 20, f[2]) > FAR_SQR) {
                camera.teleportTo(level, f[0], f[1] + 20, f[2], Set.of(), camera.getYRot(), camera.getXRot(), false);
            }
            Net.sendField(camera, f[0], f[1], f[2], (float) f[3]);
            cineCamera = cameraId;
            return;
        }

        if (target == null) return;
        if (!cine) {
            if (camera.getCamera() != target) camera.setCamera(target);
            return;
        }
        // The client flies the camera account itself; the server only keeps it within tracking range.
        if (camera.getCamera() != camera) camera.setCamera(camera);
        if (camera.level() != target.level() || camera.distanceToSqr(target) > FAR_SQR) {
            camera.teleportTo(target.level(), target.getX(), target.getY() + 2, target.getZ(),
                    Set.of(), camera.getYRot(), camera.getXRot(), false);
        }
        Net.send(camera, target.getId(), (hero ? Net.HERO : 0) | (big ? Net.BIG : 0) | styleFlag());
        cineCamera = cameraId;
    }

    /** True while this account is the camera the server is directing. */
    public static boolean driving(UUID id) {
        return id.equals(cineCamera);
    }

    private static void crowdHeat(List<ServerPlayer> field, Map<UUID, Float> out) {
        int n = field.size();
        float[] heat = new float[n];
        for (int i = 0; i < n; i++) heat[i] = director.heat(field.get(i).getUUID());
        for (int i = 0; i < n; i++) {
            ServerPlayer a = field.get(i);
            for (int j = i + 1; j < n; j++) {
                if (heat[i] == 0 && heat[j] == 0) continue;
                ServerPlayer b = field.get(j);
                if (a.level() != b.level() || a.distanceToSqr(b) > CROWD_SQR) continue;
                if (heat[j] > 0) out.merge(a.getUUID(), heat[j] * 0.5f, Float::sum);
                if (heat[i] > 0) out.merge(b.getUUID(), heat[i] * 0.5f, Float::sum);
            }
        }
    }

    /** Two brawls of similar size far apart: one close shot cannot show both. */
    private static boolean multiFront(List<ServerPlayer> field, Map<UUID, Float> crowd) {
        ServerPlayer top = null;
        float topScore = 0;
        for (ServerPlayer p : field) {
            float v = director.heat(p.getUUID()) + crowd.getOrDefault(p.getUUID(), 0f);
            if (v > topScore) { topScore = v; top = p; }
        }
        if (top == null) return false;
        float other = 0;
        for (ServerPlayer p : field) {
            if (p.level() == top.level() && p.distanceToSqr(top) <= FRONT_SQR) continue;
            other = Math.max(other, director.heat(p.getUUID()) + crowd.getOrDefault(p.getUUID(), 0f));
        }
        return other >= Config.MIN_HEAT.get() && other >= topScore * 0.6f;
    }

    /** {x, y, z, radius} of the fight in this level; the farthest fifth of the fighters is ignored. */
    private static double[] fieldOf(List<ServerPlayer> field, ServerLevel level) {
        ArrayList<ServerPlayer> in = new ArrayList<>();
        for (ServerPlayer p : field) if (p.level() == level) in.add(p);
        double x = 0, y = 0, z = 0;
        for (ServerPlayer p : in) { x += p.getX(); y += p.getY(); z += p.getZ(); }
        int n = Math.max(1, in.size());
        final double cx = x / n, cz = z / n;
        in.sort(Comparator.comparingDouble(p -> sq(p.getX() - cx) + sq(p.getZ() - cz)));
        int keep = Math.max(1, (int) Math.ceil(in.size() * 0.8));
        x = y = z = 0;
        for (int i = 0; i < keep && i < in.size(); i++) { x += in.get(i).getX(); y += in.get(i).getY(); z += in.get(i).getZ(); }
        x /= keep; y /= keep; z /= keep;
        double r = 0;
        for (int i = 0; i < keep && i < in.size(); i++) {
            r = Math.max(r, Math.sqrt(sq(in.get(i).getX() - x) + sq(in.get(i).getZ() - z)));
        }
        return new double[] {x, y, z, Math.max(10, Math.min(64, r))};
    }

    private static double sq(double v) { return v * v; }

    public static int styleFlag() {
        String style = Config.STYLE.get();
        return "tower".equals(style) ? Net.TOWER : "action".equals(style) ? Net.ACTION : 0;
    }

    private static void stopCine(MinecraftServer server) {
        if (cineCamera == null) return;
        ServerPlayer p = server.getPlayerList().getPlayer(cineCamera);
        if (p != null) Net.send(p, -1, 0);
        cineCamera = null;
    }

    public static void serverStopped() {
        if (logStarted) { CamLog.stop(); logStarted = false; }
        resetState();
    }

    public static boolean pin(MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p == null) return false;
        ensureDirector();
        director.pin(id);
        return true;
    }

    public static void release() {
        if (director != null) director.release();
    }

    public static void reload() {
        UUID pin = director != null ? director.pinned() : null;
        director = newDirector();
        if (pin != null) director.pin(pin);
    }

    public static String status(MinecraftServer server) {
        StringBuilder sb = new StringBuilder();
        sb.append(Config.ENABLED.get() ? "ON" : "OFF");
        sb.append(Fights.FAIR_ROLL ? " | Fair Roll events" : " | all players");
        if (director == null) { sb.append(" (idle)"); return sb.toString(); }
        sb.append(" | target: ");
        if (currentTarget != null) {
            ServerPlayer t = server.getPlayerList().getPlayer(currentTarget);
            sb.append(t != null ? t.getGameProfile().name() : currentTarget.toString());
            sb.append(String.format(" (heat %.1f)", director.heat(currentTarget)));
        } else sb.append("none");
        UUID pin = director.pinned();
        if (pin != null) {
            ServerPlayer t = server.getPlayerList().getPlayer(pin);
            sb.append(" | pinned: ").append(t != null ? t.getGameProfile().name() : pin.toString());
        }
        if (bigNow) sb.append(overviewUntil > nowSec ? " | big event (overview)" : " | big event");
        sb.append(" | switches/min: ").append(director.switchesLastMinute());
        long drop = CamLog.dropped();
        if (drop > 0) sb.append(" | dropped: ").append(drop);
        return sb.toString();
    }

    private static void resetState() {
        if (director != null) director.reset();
        snapshot.clear();
        currentTarget = null;
        nowSec = 0;
        highlights.clear();
        lastDown.clear();
        lastHero = -1000;
        overviewUntil = 0;
        overviewEnd = -100000;
        bigNow = false;
    }

    private static void ensureDirector() {
        if (director == null) director = newDirector();
    }

    private static Director newDirector() {
        return new Director(new Director.Params(
                Config.DWELL.get(), Config.MAJOR_DWELL.get(),
                Config.HYSTERESIS.get().floatValue(), Config.HALF_LIFE.get().floatValue(),
                Config.MIN_HEAT.get().floatValue(), Config.FREE_CHUNKS.get(),
                Config.HOP_PENALTY.get().floatValue(), Config.MAX_SWITCH.get()));
    }

    private static void ensureLog(MinecraftServer server) {
        if (!logStarted) {
            Path folder = server.getServerDirectory().resolve("config").resolve("autocam");
            CamLog.start(folder);
            logStarted = true;
        }
    }

    private static ServerPlayer findCamera(MinecraftServer server, List<? extends String> names) {
        for (Object name : names) {
            String s = name.toString().trim();
            ServerPlayer p = server.getPlayerList().getPlayerByName(s);
            if (p != null) return p;
            try {
                UUID uuid = UUID.fromString(s);
                p = server.getPlayerList().getPlayer(uuid);
                if (p != null) return p;
            } catch (IllegalArgumentException ignored) {}
        }
        return null;
    }

    /** Nobody has fought yet: stays with whom it shows, or takes the first player it may show. */
    private static UUID anybody(MinecraftServer server, Fights fights, UUID cameraId) {
        if (!gone(server, currentTarget)) return currentTarget;
        for (UUID id : fights.ids()) {
            if (eligible(server, fights, id, cameraId)) return id;
        }
        return null;
    }

    /** Not to be seen any more; somebody who just died still is. */
    private static boolean gone(MinecraftServer server, UUID id) {
        ServerPlayer p = id == null ? null : server.getPlayerList().getPlayer(id);
        return p == null || p.isSpectator();
    }

    private static long delta(long[] cur, long[] prev, int what) {
        return Math.max(0, cur[what] - prev[what]);
    }

    private static int chunkDist(ServerPlayer camera, MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p == null) return Integer.MAX_VALUE;
        int dx = Math.abs(p.getBlockX() - camera.getBlockX()) >> 4;
        int dz = Math.abs(p.getBlockZ() - camera.getBlockZ()) >> 4;
        return Math.max(dx, dz);
    }

    private static int openDist(ServerPlayer camera, MinecraftServer server, UUID id) {
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        int most = Config.FREE_CHUNKS.get() + OPEN_CHUNKS;
        return p == null || p.level() != camera.level() ? most : Math.min(most, chunkDist(camera, server, id));
    }

    private static boolean eligible(MinecraftServer server, Fights fights, UUID id, UUID cameraId) {
        if (id.equals(cameraId)) return false;
        if (!fights.ids().contains(id)) return false;
        ServerPlayer p = server.getPlayerList().getPlayer(id);
        if (p == null) return false;
        if (!p.isAlive()) return false;
        if (p.isSpectator()) return false;
        return true;
    }
}
