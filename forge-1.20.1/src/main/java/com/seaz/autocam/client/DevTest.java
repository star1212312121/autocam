package com.seaz.autocam.client;

import com.seaz.autocam.AutocamMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

/** Bot-driven check of the broadcast camera in a real client (dev runs only, not in the jar). */
public final class DevTest {
    private DevTest() {}

    private static final String WORLD = "autocam_devtest";
    private static final List<String> LOG = new ArrayList<>();
    private static int stage, wait, timeout, shots, failed, passed, run;
    private static boolean isolated;
    private static Vec3 towerAt;
    private static int joltsAt;
    private static double worst;
    // Shake meter: how much the turn rate / speed of the camera changes from one tick to the next.
    private static float yawA, pitchA, yawV, pitchV;
    private static Vec3 posA = Vec3.ZERO, posV = Vec3.ZERO;
    private static int cutsA, calm;
    private static double turnJerk, moveJerk;
    // The same thing per rendered frame: what the viewer really sees.
    private static long frameAt;
    private static double frameGame;
    private static int ticksSeen;
    private static float fYaw, fPitch;
    private static Vec3 fPos = Vec3.ZERO;
    private static double fTurnV, fMoveV, frameTurnJerk, frameMoveJerk, frameWorstMs;
    private static int frames, fCuts, fCalm;
    private static long framesSince;

    public static void init() {
        MinecraftForge.EVENT_BUS.register(DevTest.class);
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (!isolated) {
            isolated = true;
            long window = mc.getWindow().getWindow();
            org.lwjgl.glfw.GLFW.glfwSetKeyCallback(window, null);
            org.lwjgl.glfw.GLFW.glfwSetCharModsCallback(window, null);
            org.lwjgl.glfw.GLFW.glfwSetMouseButtonCallback(window, null);
            org.lwjgl.glfw.GLFW.glfwSetCursorPosCallback(window, null);
            org.lwjgl.glfw.GLFW.glfwSetScrollCallback(window, null);
        }
        net.minecraft.client.KeyMapping.releaseAll();
        if (mc.mouseHandler.isMouseGrabbed()) mc.mouseHandler.releaseMouse();
        ticksSeen++;
        meter(mc);
        if (wait > 0) { wait--; return; }
        try {
            step(mc);
        } catch (Throwable t) {
            log("EXCEPTION at stage " + stage + ": " + t);
            AutocamMod.LOG.error("[devtest]", t);
            failed++;
            finish(mc);
        }
    }

    private static void step(Minecraft mc) throws Exception {
        switch (stage) {
            case 0 -> {
                if (mc.screen != null && mc.screen.getClass().getSimpleName().contains("Onboarding")) {
                    mc.options.onboardAccessibility = false;
                    mc.options.save();
                    mc.setScreen(new TitleScreen(true));
                    return;
                }
                if (!(mc.screen instanceof TitleScreen)) return;
                wipe(mc.gameDirectory.toPath().resolve("saves").resolve(WORLD));
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.EASY, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261122L, false, false),
                        ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
                stage = 1;
                timeout = 20 * 120;
            }
            case 1 -> {
                if (mc.player != null && mc.level != null && mc.screen == null) {
                    mc.options.hideGui = true;
                    mc.options.pauseOnLostFocus = false;
                    cmd(mc, "gamerule doDaylightCycle false");
                    cmd(mc, "gamerule doMobSpawning false");
                    cmd(mc, "time set 6000");
                    cmd(mc, "weather clear");
                    cmd(mc, "kill @e[type=!player]");
                    cmd(mc, "autocam style broadcast");
                    cmd(mc, "gamemode spectator");
                    cmd(mc, "tp @s 0.5 -55 0.5");
                    summon(mc, "camA", 0.5, 8.5, 0);
                    next(40);
                } else if (--timeout <= 0) {
                    log("world never loaded");
                    failed++;
                    finish(mc);
                }
            }
            case 2 -> {
                cmd(mc, "autocam preview @e[tag=camA,limit=1] broadcast");
                next(70);
            }
            case 3 -> {
                Entity a = tagged(mc, "camA");
                check(ClientCam.active(), "preview packet reaches the client");
                check(ClientCam.shot() == ClientCam.Shot.FOLLOW, "one subject alone = follow shot, got " + ClientCam.shot());
                double d = ClientCam.cameraPos().distanceTo(a.position());
                check(d > 3.5 && d < 8, "follow shot keeps 3.5-8 blocks, got " + d);
                check(ClientCam.cameraPos().z < a.getZ(), "follow shot sits behind the subject");
                check(sees(mc, a) > 0.9, "follow shot looks at the subject, dot " + sees(mc, a));
                shot(mc, "follow");
                summon(mc, "camB", 3.5, 8.5, 90);
                next(100);
            }
            case 4 -> {
                check(ClientCam.shot() == ClientCam.Shot.DUEL, "two close subjects = duel shot, got " + ClientCam.shot());
                check(sees(mc, tagged(mc, "camA")) > 0.75 && sees(mc, tagged(mc, "camB")) > 0.75, "duel shot frames both fighters");
                shot(mc, "duel");
                summon(mc, "camC", -3.5, 11.5, 180);
                summon(mc, "camD", 2.5, 13.5, 180);
                next(110);
            }
            case 5 -> {
                check(ClientCam.shot() == ClientCam.Shot.MASTER, "three or more = wide master shot, got " + ClientCam.shot());
                check(ClientCam.cameraPos().y - tagged(mc, "camA").getY() >= 4, "master shot is raised");
                boolean all = true;
                for (String tag : new String[] {"camA", "camB", "camC", "camD"}) all &= sees(mc, tagged(mc, tag)) > 0.7;
                check(all, "master shot frames the whole group");
                shot(mc, "master");
                cmd(mc, "autocam preview @e[tag=camA,limit=1] hero");
                next(30);
            }
            case 6 -> {
                check(ClientCam.shot() == ClientCam.Shot.HERO, "hero flag = close-up, got " + ClientCam.shot());
                double d = ClientCam.cameraPos().distanceTo(tagged(mc, "camA").position());
                check(d < 5.5, "close-up is within 5.5 blocks, got " + d);
                shot(mc, "hero");
                next(80);
            }
            case 7 -> {
                check(ClientCam.shot() != ClientCam.Shot.HERO, "close-up ends by itself");
                cmd(mc, "kill @e[tag=camB]");
                cmd(mc, "kill @e[tag=camC]");
                cmd(mc, "kill @e[tag=camD]");
                cmd(mc, "fill -3 -60 5 3 -55 5 minecraft:stone");
                next(120);
            }
            case 8 -> {
                Vec3 c = ClientCam.cameraPos();
                check(ClientCam.shot() == ClientCam.Shot.FOLLOW, "back to follow shot when alone, got " + ClientCam.shot());
                check(c.z > 6, "camera stays in front of a wall behind the subject, z " + c.z);
                check(mc.level.getBlockState(BlockPos.containing(c)).isAir(), "camera is not inside a block");
                shot(mc, "wall");
                cmd(mc, "fill -3 -60 5 3 -55 5 minecraft:air");
                run = 0;
                next(20);
            }
            case 9 -> {
                cmd(mc, "execute as @e[tag=camA] at @s run tp @s ~ ~ ~0.2");
                if (++run == 5) joltsAt = ClientCam.jolts();
                if (run == 90) {
                    Entity a = tagged(mc, "camA");
                    check(ClientCam.jolts() == joltsAt, "nothing else moves the camera while it follows, jolts " + (ClientCam.jolts() - joltsAt));
                    double d = ClientCam.cameraPos().distanceTo(a.position());
                    check(d < 9, "camera keeps up with a running subject, distance " + d);
                    check(ClientCam.cameraPos().z < a.getZ(), "camera chases from behind");
                    check(sees(mc, a) > 0.9, "running subject stays centred, dot " + sees(mc, a));
                    shot(mc, "run");
                    summon(mc, "camE", 2.5, a.getZ() + 2, 180);
                    cmd(mc, "autocam preview @e[tag=camA,limit=1] tower");
                    next(50);
                }
            }
            case 10 -> {
                Entity a = tagged(mc, "camA");
                check(ClientCam.shot() == ClientCam.Shot.TOWER, "tower style = fixed high camera, got " + ClientCam.shot());
                check(ClientCam.cameraPos().y - a.getY() >= 8, "tower camera is high above the action");
                check(sees(mc, a) > 0.97, "tower camera aims at the action, dot " + sees(mc, a));
                shot(mc, "tower");
                towerAt = ClientCam.cameraPos();
                run = 0;
                next(1);
            }
            case 11 -> {
                cmd(mc, "execute as @e[tag=camA] at @s run tp @s ~ ~ ~0.2");
                if (++run == 60) {
                    Entity a = tagged(mc, "camA");
                    check(ClientCam.cameraPos().distanceTo(towerAt) < 0.01, "tower camera does not move while the subject runs 12 blocks");
                    check(sees(mc, a) > 0.95, "tower camera pans with the subject, dot " + sees(mc, a));
                    check(ClientCam.fov() < 60, "tower camera zooms in, fov " + ClientCam.fov());
                    shot(mc, "tower_pan");
                    for (int i = 0; i < 10; i++) {
                        double ang = Math.PI * 2 * i / 10, r = 4 + (i % 3) * 4;
                        cmd(mc, String.format(java.util.Locale.ROOT, "execute at @e[tag=camA,limit=1] run summon minecraft:husk ~%.1f -60 ~%.1f {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"crowd\"]}",
                                Math.cos(ang) * r, Math.sin(ang) * r));
                    }
                    cmd(mc, "autocam preview @e[tag=camA,limit=1] overview");
                    next(60);
                }
            }
            case 12 -> {
                Entity a = tagged(mc, "camA");
                Vec3 c = ClientCam.cameraPos();
                check(ClientCam.shot() == ClientCam.Shot.OVERVIEW, "overview message = whole-field shot, got " + ClientCam.shot());
                check(c.y - a.getY() >= 18, "overview camera is very high, " + (c.y - a.getY()));
                double flat = Math.sqrt((c.x - a.getX()) * (c.x - a.getX()) + (c.z - a.getZ()) * (c.z - a.getZ()));
                check(flat >= 28, "overview camera stands well back, " + flat);
                check(sees(mc, a) > 0.95, "overview looks at the middle of the field, dot " + sees(mc, a));
                check(mc.player.position().distanceTo(c) < 3, "the server accepted the long cut (jump), off by " + mc.player.position().distanceTo(c));
                shot(mc, "overview");
                towerAt = c;
                next(60);
            }
            case 13 -> {
                double moved = ClientCam.cameraPos().distanceTo(towerAt);
                check(moved > 1 && moved < 12, "overview drifts slowly around the field, moved " + moved);
                smooth("everything up to the overview", 99, 99);
                cmd(mc, "autocam preview @e[tag=camA,limit=1] big");
                next(110);
            }
            case 14 -> {
                check(ClientCam.shot() == ClientCam.Shot.MASTER, "big event = wide shot of the brawl, got " + ClientCam.shot());
                int seen = 0, total = 0;
                for (Entity e : mc.level.entitiesForRendering()) {
                    if (!e.getTags().isEmpty() || !(e instanceof net.minecraft.world.entity.monster.Husk)) continue;
                    total++;
                    if (sees(mc, e) > 0.6) seen++;
                }
                check(total >= 10 && seen >= total - 1, "big-event shot frames the crowd, " + seen + "/" + total);
                shot(mc, "big_brawl");
                cmd(mc, "autocam preview @e[tag=camA,limit=1] hero");
                next(30);
            }
            case 15 -> {
                check(ClientCam.shot() == ClientCam.Shot.HERO, "highlight close-up cuts in from the wide shot, got " + ClientCam.shot());
                shot(mc, "highlight");
                cmd(mc, "kill @e[tag=crowd]");
                cmd(mc, "execute at @e[tag=camA,limit=1] run summon minecraft:husk ~2.5 -60 ~1 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"crowd\"]}");
                cmd(mc, "kill @e[tag=camE]");
                cmd(mc, "autocam preview @e[tag=camA,limit=1] action");
                turnJerk = 0;
                moveJerk = 0;
                next(120);
            }
            case 16 -> {
                Entity a = tagged(mc, "camA");
                check(ClientCam.shot() == ClientCam.Shot.ACTION, "action style = street-level cameraman, got " + ClientCam.shot());
                double d = ClientCam.cameraPos().distanceTo(a.position());
                check(d > 2 && d < 11, "action camera stays close, " + d);
                check(ClientCam.cameraPos().y - a.getY() < 6.5, "action camera stays low, " + (ClientCam.cameraPos().y - a.getY()));
                check(sees(mc, a) > 0.8, "action camera keeps the fighter in frame, dot " + sees(mc, a));
                shot(mc, "action_" + ClientCam.angle());
                run = ClientCam.angle();
                towerAt = ClientCam.cameraPos();
                next(130);
            }
            case 17 -> {
                Entity a = tagged(mc, "camA");
                check(ClientCam.angle() != run || ClientCam.cameraPos().distanceTo(towerAt) > 3, "action camera cuts to a new angle, " + run + " -> " + ClientCam.angle());
                check(sees(mc, a) > 0.8, "fighter still in frame after the cut, dot " + sees(mc, a));
                shot(mc, "action_" + ClientCam.angle());
                run = ClientCam.angle();
                next(130);
            }
            case 18 -> {
                check(ClientCam.angle() != run, "and to a third angle, " + run + " -> " + ClientCam.angle());
                smooth("action angles", 1.5, 0.08);
                shot(mc, "action_" + ClientCam.angle());
                ClientCam.cutTo(4);
                next(30);
            }
            case 19 -> {
                Entity a = tagged(mc, "camA");
                Vec3 c = ClientCam.cameraPos();
                check(ClientCam.angle() == 4, "ground-level angle, got " + ClientCam.angle());
                check(c.y - a.getY() < 0.9, "camera sits on the ground, " + (c.y - a.getY()));
                check(c.distanceTo(a.position()) < 7, "and close, " + c.distanceTo(a.position()));
                check(mc.player.getXRot() < -5, "looking up at the fighters, pitch " + mc.player.getXRot());
                check(sees(mc, a) > 0.7, "fighter in frame from the ground, dot " + sees(mc, a));
                check(Math.abs(ClientCam.roll()) > 3, "tilted horizon, roll " + ClientCam.roll());
                smooth("ground-level angle", 1.5, 0.08);
                shot(mc, "low");
                ClientCam.cutTo(5);
                next(30);
            }
            case 20 -> {
                Entity a = tagged(mc, "camA"), b = tagged(mc, "crowd");
                Vec3 c = ClientCam.cameraPos();
                check(ClientCam.angle() == 5, "over-the-shoulder angle, got " + ClientCam.angle());
                double da = Math.sqrt(Math.pow(c.x - a.getX(), 2) + Math.pow(c.z - a.getZ(), 2));
                check(da < 3.2, "camera right behind the fighter, " + da);
                check(da < c.distanceTo(b.position()), "fighter is nearer than the opponent");
                check(sees(mc, b) > 0.9, "opponent in the middle of the frame, dot " + sees(mc, b));
                smooth("over-the-shoulder angle", 1.5, 0.08);
                shot(mc, "shoulder");
                ClientCam.cutTo(3);
                next(35);
            }
            case 21 -> {
                check(ClientCam.angle() == 3, "back on the high angle, got " + ClientCam.angle());
                cmd(mc, "damage @e[tag=crowd,limit=1] 1");
                run = 0;
                worst = 0;
                next(0);
            }
            case 22 -> {
                if (run == 6) shot(mc, "impact");
                if (++run == 14) {
                    smooth("a hit", 1.5, 0.08);
                    check(ClientCam.angle() == 4 || ClientCam.angle() == 5, "a hit cuts from the far angle to a close one, got " + ClientCam.angle());
                    cmd(mc, "kill @e[tag=crowd]");
                    run = -40;
                    worst = 1;
                    next(0);
                }
            }
            case 23 -> {
                // A dash attack: 18 blocks in 12 ticks, then the fighter stops dead.
                if (run < 0) { if (++run == 0) { turnJerk = 0; moveJerk = 0; } return; }
                if (run < 12) cmd(mc, "execute as @e[tag=camA] at @s run tp @s ~1.5 ~ ~");
                if (run > 2) worst = Math.min(worst, sees(mc, tagged(mc, "camA")));
                if (run == 8) shot(mc, "dash");
                if (++run == 30) {
                    Entity a = tagged(mc, "camA");
                    check(worst > 0.75, "a dashing fighter never leaves the frame, worst dot " + worst);
                    check(sees(mc, a) > 0.95, "centred again a second after the dash, dot " + sees(mc, a));
                    double d = ClientCam.cameraPos().distanceTo(a.position());
                    check(d < 12, "camera caught up after the dash, distance " + d);
                    smooth("dash", 6, 0.6);
                    shot(mc, "dash_end");
                    cmd(mc, "execute at @e[tag=camA,limit=1] run summon minecraft:husk ~14 -60 ~ {NoAI:1b,Silent:1b,PersistenceRequired:1b,Tags:[\"rusher\"]}");
                    run = 0;
                    worst = 1;
                    next(60);
                }
            }
            case 24 -> {
                // Someone charges in from 14 blocks away.
                if (run < 10) cmd(mc, "execute as @e[tag=rusher] at @s run tp @s ~-1.2 ~ ~");
                if (run >= 5 && run < 10) worst = Math.min(worst, sees(mc, tagged(mc, "rusher")));
                if (run == 6) shot(mc, "incoming");
                if (++run == 14) {
                    check(worst > 0.6, "an attacker charging in is in frame before he lands, worst dot " + worst);
                    smooth("incoming attacker", 6, 0.6);
                    cmd(mc, "autocam preview stop");
                    next(15);
                }
            }
            case 25 -> {
                check(!ClientCam.active(), "preview stop releases the camera");
                finish(mc);
            }
            default -> {}
        }
    }

    @SubscribeEvent
    public static void onFrame(TickEvent.RenderTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !ClientCam.active()) { fCalm = 0; return; }
        net.minecraft.client.Camera c = mc.gameRenderer.getMainCamera();
        long now = System.nanoTime();
        double ms = (now - frameAt) / 1e6;
        frameAt = now;
        float yaw = c.getYRot(), pitch = c.getXRot();
        Vec3 pos = c.getPosition();
        // Speeds per 50 ms, so the numbers compare with the per-tick meter.
        // Game time, not wall time: a slow frame (a screenshot) must not read as a jump.
        double at = ticksSeen + mc.getFrameTime();
        if (at - frameGame < 0.02) return;
        double k = 1 / (at - frameGame);
        frameGame = at;
        double turnV = Math.hypot(net.minecraft.util.Mth.wrapDegrees(yaw - fYaw), pitch - fPitch) * k;
        double moveV = pos.distanceTo(fPos) * k;
        if (ClientCam.cuts() != fCuts) fCalm = 0;
        else if (++fCalm > 6 && ms < 200 && k > 0) {
            frames++;
            frameWorstMs = Math.max(frameWorstMs, ms);
            frameTurnJerk = Math.max(frameTurnJerk, Math.abs(turnV - fTurnV));
            frameMoveJerk = Math.max(frameMoveJerk, Math.abs(moveV - fMoveV));
        }
        fCuts = ClientCam.cuts();
        fYaw = yaw; fPitch = pitch; fPos = pos; fTurnV = turnV; fMoveV = moveV;
    }

    private static void meter(Minecraft mc) {
        if (mc.player == null || !ClientCam.active()) { calm = 0; return; }
        float yaw = mc.player.getYRot(), pitch = mc.player.getXRot();
        Vec3 pos = mc.player.position();
        float yv = net.minecraft.util.Mth.wrapDegrees(yaw - yawA), pv = pitch - pitchA;
        Vec3 v = pos.subtract(posA);
        if (ClientCam.cuts() != cutsA) calm = 0;
        else if (++calm > 2) {
            turnJerk = Math.max(turnJerk, Math.max(Math.abs(yv - yawV), Math.abs(pv - pitchV)));
            moveJerk = Math.max(moveJerk, v.subtract(posV).length());
        }
        cutsA = ClientCam.cuts();
        yawA = yaw; pitchA = pitch; yawV = yv; pitchV = pv; posA = pos; posV = v;
    }

    /** Reports and resets the shake meter. */
    private static void smooth(String what, double turnMax, double moveMax) {
        if (turnMax < 2) check(frameTurnJerk < 0.6 && frameMoveJerk < 0.05, what + ": glides without steps between frames, turn "
                + String.format("%.2f", frameTurnJerk) + ", move " + String.format("%.3f", frameMoveJerk));
        check(turnJerk <= turnMax && moveJerk <= moveMax,
                what + ": no shake, turn jerk " + String.format("%.2f", turnJerk) + " deg/tick2 (max " + turnMax
                        + "), move jerk " + String.format("%.3f", moveJerk) + " (max " + moveMax + ")");
        long now = System.nanoTime();
        log("INFO " + what + " per frame: turn jerk " + String.format("%.2f", frameTurnJerk) + ", move jerk "
                + String.format("%.3f", frameMoveJerk) + ", worst frame " + String.format("%.1f", frameWorstMs) + " ms, "
                + String.format("%.0f", frames * 1e9 / Math.max(1, now - framesSince)) + " fps, jolts " + ClientCam.jolts());
        frameTurnJerk = 0;
        frameMoveJerk = 0;
        frameWorstMs = 0;
        frames = 0;
        framesSince = now;
        turnJerk = 0;
        moveJerk = 0;
    }

    private static void next(int ticks) {
        stage++;
        wait = ticks;
    }

    private static void cmd(Minecraft mc, String command) {
        IntegratedServer server = mc.getSingleplayerServer();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayers().get(0);
            server.getCommands().performPrefixedCommand(sp.createCommandSourceStack().withPermission(4), command);
        });
    }

    private static void summon(Minecraft mc, String tag, double x, double z, int yaw) {
        cmd(mc, "summon minecraft:husk " + x + " -60 " + z + " {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[" + yaw + "f,0f],Tags:[\"" + tag + "\"]}");
    }

    private static Entity tagged(Minecraft mc, String tag) {
        for (Entity e : mc.getSingleplayerServer().overworld().getAllEntities()) {
            if (e.getTags().contains(tag)) return mc.level.getEntity(e.getId());
        }
        throw new IllegalStateException("no entity tagged " + tag);
    }

    /** 1 = dead centre of the view. */
    private static double sees(Minecraft mc, Entity e) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 to = e.position().add(0, e.getBbHeight() * 0.6, 0).subtract(eye).normalize();
        return mc.player.getLookAngle().dot(to);
    }

    private static void check(boolean ok, String what) {
        if (ok) passed++; else failed++;
        log((ok ? "PASS " : "FAIL ") + what);
    }

    private static void log(String line) {
        LOG.add(line);
        AutocamMod.LOG.info("[devtest] {}", line);
    }

    private static void shot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, String.format("cam_%02d_%s.png", ++shots, name), mc.getMainRenderTarget(), m -> {});
    }

    private static void finish(Minecraft mc) {
        stage = 99;
        log("RESULT " + passed + " passed, " + failed + " failed");
        try {
            Files.write(mc.gameDirectory.toPath().resolve("autocam_devtest.log"), LOG);
        } catch (IOException ignored) {}
        mc.stop();
    }

    private static void wipe(Path dir) throws IOException {
        if (!Files.exists(dir)) return;
        try (Stream<Path> s = Files.walk(dir)) {
            s.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
        }
    }
}
