package com.seaz.autocam.client;

import com.seaz.autocam.AutocamMod;
import com.seaz.autocam.Net;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;

/** Sports-broadcast camera: moves the spectator camera account itself, so no mixin is needed. */
public final class ClientCam {
    private ClientCam() {}

    public enum Shot { FOLLOW, DUEL, MASTER, HERO, TOWER, OVERVIEW, ACTION }

    private static final double GROUP_RANGE = 12, BIG_RANGE = 16, DUEL_RANGE = 8, SNAP_DISTANCE = 10;
    private static final int SHOT_HOLD_TICKS = 60, HERO_TICKS = 80;

    private static int targetId = -1;
    private static boolean snapNext;
    private static int heroTicks;
    private static Shot shot = Shot.FOLLOW;
    private static int shotAge;
    private static boolean placed;
    private static Vec3 cam = Vec3.ZERO, focus = Vec3.ZERO;
    // Radians. followYaw = where the subject is heading; the others = direction from subject to camera.
    private static double followYaw, sideYaw;
    private static boolean tower, anchored;
    private static int blockedTicks;
    private static double fov = 70, fovO = 70;
    private static boolean fovOn;
    private static boolean big, overview, overviewFresh;
    private static Vec3 fieldCentre = Vec3.ZERO;
    private static double fieldRadius, orbitYaw;
    // What apply() left on the player last tick; anything else means the server moved it.
    private static double lastX, lastY, lastZ;
    private static float lastYaw, lastPitch;
    private static int jolts;
    // Action style: a cameraman at street level who cuts between a few close angles.
    private static final int CHASE = 0, FRONT = 1, SIDE = 2, HIGH = 3, LOW = 4, SHOULDER = 5;
    private static final double[] ACTION_SIDES = {0, 30, -30, 60, -60, 100, -100, 180};
    private static boolean action;
    private static int angle, angleAge, angleHold, angleSeq;
    private static double actYaw;
    /** 0..1, how fast the subject moved lately (dash attacks); decays over about a second. */
    private static double rush;
    // Hard angles: ground-level wide shot, over the shoulder, and a punch-in when a hit lands.
    private static int forced = -1, hurtSeen;
    private static double shoulderOff;
    private static int cuts;
    // What the renderer blends between ticks. The game never blends the local player's own rotation,
    // so without this the view would turn in 20 steps a second while it glides.
    private static Vec3 rCam = Vec3.ZERO, rCamO = Vec3.ZERO, rFocus = Vec3.ZERO, rFocusO = Vec3.ZERO;
    private static boolean driven;
    private static double roll, rollO, wantRoll, zoom = 1, zoomO = 1, wantZoom = 1;
    private static final double[] TOWER_SIDES = {0, 45, -45, 90, -90, 135, -135, 180};

    public static void init() {
        MinecraftForge.EVENT_BUS.register(ClientCam.class);
        if (!System.getProperty("autocam.devtest", "").isEmpty()) {
            try {
                Class.forName("com.seaz.autocam.client.DevTest").getMethod("init").invoke(null);
            } catch (ReflectiveOperationException e) {
                AutocamMod.LOG.error("autocam devtest is not in this build", e);
            }
        }
    }

    public static void accept(int entityId, int flags) {
        if (entityId < 0) { stop(); return; }
        if (entityId != targetId) {
            targetId = entityId;
            snapNext = true;
            shotAge = SHOT_HOLD_TICKS;
        }
        if ((flags & Net.HERO) != 0) heroTicks = HERO_TICKS;
        tower = (flags & Net.TOWER) != 0;
        big = (flags & Net.BIG) != 0;
        action = (flags & Net.ACTION) != 0;
        if (overview) {
            overview = false;
            anchored = false;
            snapNext = true;
        }
    }

    public static void acceptField(double x, double y, double z, double radius) {
        if (!overview) overviewFresh = true;
        overview = true;
        fieldCentre = new Vec3(x, y, z);
        fieldRadius = radius;
    }

    /** Times something other than this class moved the camera (server teleports). */
    public static int jolts() { return jolts; }

    /** Action style: 0 chase, 1 low front, 2 side, 3 high three-quarter, 4 ground level, 5 over the shoulder. */
    public static int angle() { return angle; }

    public static double roll() { return roll; }

    /** Hard cuts so far (a cut is not a shake). */
    public static int cuts() { return cuts; }

    /** Cut to this action angle on the next tick. */
    public static void cutTo(int a) { forced = a; }

    public static double fov() { return fov; }

    public static boolean active() { return targetId >= 0 || overview; }
    public static Shot shot() { return shot; }
    public static Vec3 cameraPos() { return cam; }

    private static void stop() {
        targetId = -1;
        placed = false;
        anchored = false;
        heroTicks = 0;
        overview = false;
        fovOn = false;
        driven = false;
        forced = -1;
        roll = rollO = wantRoll = 0;
        zoom = zoomO = wantZoom = 1;
    }

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) {
        stop();
        Net.CHANNEL.sendToServer(new Net.Hello());
        Net.CHANNEL.sendToServer(new Net.Caps(Net.CLIENT_VERSION));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut e) {
        stop();
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        driven = false;
        if (!active()) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) { stop(); return; }
        if (!p.isSpectator() || mc.isPaused()) return;
        wantRoll = 0;
        wantZoom = 1;

        if (overview) { overview(mc, p); return; }

        Entity t = mc.level.getEntity(targetId);
        if (t == null || !t.isAlive()) { snapNext = true; return; }
        final double range = big ? BIG_RANGE : GROUP_RANGE;

        boolean playersOnly = t instanceof Player;
        List<LivingEntity> near = mc.level.getEntitiesOfClass(LivingEntity.class,
                t.getBoundingBox().inflate(range),
                o -> o != t && o != p && o.isAlive() && !o.isSpectator() && !(o instanceof ArmorStand)
                        && (!playersOnly || o instanceof Player)
                        && o.distanceToSqr(t) <= range * range);
        LivingEntity opponent = null;
        double best = DUEL_RANGE * DUEL_RANGE;
        for (LivingEntity o : near) {
            double d = o.distanceToSqr(t);
            if (d < best) { best = d; opponent = o; }
        }

        double speed = Math.sqrt(sq(t.getX() - t.xo) + sq(t.getZ() - t.zo));
        double fast = Math.min(1, speed / 1.2);
        rush = fast > rush ? rush + (fast - rush) * 0.25 : rush * 0.95;
        if (opponent == null) {
            // Someone charging in from far away is the next thing to happen: frame him before he lands.
            double fastest = 0.4;
            for (LivingEntity o : near) {
                double dx = t.getX() - o.getX(), dz = t.getZ() - o.getZ();
                double len = Math.sqrt(dx * dx + dz * dz);
                if (len < 0.1) continue;
                double closing = ((o.getX() - o.xo) * dx + (o.getZ() - o.zo) * dz) / len;
                if (closing > fastest) { fastest = closing; opponent = o; }
            }
        }

        if (tower) {
            tower(mc, p, t, near);
            return;
        }
        anchored = false;
        fovOn = false;

        if (action && heroTicks <= 0) {
            action(mc, p, t, near, opponent);
            return;
        }

        Shot want = heroTicks > 0 ? Shot.HERO : near.size() >= 2 ? Shot.MASTER : opponent != null ? Shot.DUEL : Shot.FOLLOW;
        if (want != shot && (want == Shot.HERO || shot == Shot.HERO || shot == Shot.TOWER || shot == Shot.OVERVIEW || shot == Shot.ACTION || shotAge >= SHOT_HOLD_TICKS)) {
            shot = want;
            shotAge = 0;
            if (placed) sideYaw = Math.atan2(cam.z - t.getZ(), cam.x - t.getX());
            else sideYaw = heading(t) + Math.PI;
            followYaw = heading(t);
            if (shot == Shot.HERO && !near.isEmpty()) {
                // Start the close-up on the open side, with the crowd behind the subject.
                double gx = 0, gz = 0;
                for (LivingEntity o : near) { gx += o.getX(); gz += o.getZ(); }
                sideYaw = Math.atan2(t.getZ() - gz / near.size(), t.getX() - gx / near.size()) - Math.toRadians(40);
            }
        }
        shotAge++;

        Vec3 tp = t.position();
        double h = t.getBbHeight();
        Vec3 wantFocus, wantCam;
        switch (shot) {
            case DUEL -> {
                if (opponent == null) { wantFocus = tp.add(0, h * 0.75, 0); wantCam = side(wantFocus, sideYaw, 6, 1.8); break; }
                Vec3 op = opponent.position();
                double sep = Math.sqrt(sq(op.x - tp.x) + sq(op.z - tp.z));
                double axis = Math.atan2(op.z - tp.z, op.x - tp.x);
                // Stay on the side of the fight we are already on (180-degree rule).
                double a = axis + Math.PI / 2, b = axis - Math.PI / 2;
                double pick = Math.abs(wrap(a - sideYaw)) <= Math.abs(wrap(b - sideYaw)) ? a : b;
                sideYaw = turn(sideYaw, pick, 0.06);
                wantFocus = new Vec3((tp.x + op.x) / 2, (tp.y + op.y) / 2 + 1.2, (tp.z + op.z) / 2);
                wantCam = side(wantFocus, sideYaw, 4.0 + 0.7 * sep, 1.4 + 0.12 * sep);
            }
            case MASTER -> {
                double sx = tp.x, sy = tp.y, sz = tp.z;
                for (LivingEntity o : near) { sx += o.getX(); sy += o.getY(); sz += o.getZ(); }
                int n = near.size() + 1;
                Vec3 c = new Vec3(sx / n, sy / n, sz / n);
                double r = Math.sqrt(sq(tp.x - c.x) + sq(tp.z - c.z));
                for (LivingEntity o : near) r = Math.max(r, Math.sqrt(sq(o.getX() - c.x) + sq(o.getZ() - c.z)));
                double k = big ? 0.9 : 0.7;
                wantFocus = new Vec3(c.x * k + tp.x * (1 - k), c.y * k + tp.y * (1 - k) + 1.0, c.z * k + tp.z * (1 - k));
                wantCam = side(wantFocus, sideYaw, Math.min(big ? 26 : 22, 6.5 + 1.1 * r), 4 + 0.4 * r);
            }
            case HERO -> {
                heroTicks--;
                sideYaw += Math.toRadians(1.0);
                wantFocus = tp.add(0, h * 0.7, 0);
                wantCam = side(wantFocus, sideYaw, 3.4, 1.0);
            }
            default -> {
                followYaw = turn(followYaw, heading(t), 0.08);
                wantFocus = tp.add(0, h * 0.75, 0);
                double dx = Math.cos(followYaw), dz = Math.sin(followYaw);
                wantCam = wantFocus.add(-dx * 5 - dz * 1.3, 1.6, -dz * 5 + dx * 1.3);
            }
        }

        BlockHitResult hit = mc.level.clip(new ClipContext(wantFocus, wantCam, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 back = wantFocus.subtract(hit.getLocation());
            double len = back.length();
            wantCam = len > 0.5 ? hit.getLocation().add(back.scale(0.4 / len)) : wantFocus;
        }

        boolean snap = !placed || (snapNext && cam.distanceTo(wantCam) > SNAP_DISTANCE) || cam.distanceTo(wantCam) > 24;
        snapNext = false;
        if (snap) {
            cam = wantCam;
            focus = wantFocus;
            placed = true;
        } else {
            cam = cam.add(wantCam.subtract(cam).scale(shot == Shot.HERO ? 0.25 : Mth.clamp(0.12 + 0.025 * cam.distanceTo(wantCam), 0.12, 0.4)));
            focus = focus.add(wantFocus.subtract(focus).scale(Mth.clamp(0.25 + 0.3 * rush, 0.25, 0.55)));
        }

        apply(p, snap);
    }

    /** Street-level cameraman: stays close and low, cuts to a new angle every few seconds. */
    private static void action(Minecraft mc, LocalPlayer p, Entity t, List<LivingEntity> near, LivingEntity opponent) {
        Vec3 tp = t.position();
        double h = t.getBbHeight();
        int crowd = 0;
        for (LivingEntity o : near) if (o.distanceToSqr(t) <= DUEL_RANGE * DUEL_RANGE) crowd++;
        double sep = 0, axis = 0;
        Vec3 wantFocus = tp.add(0, h * 0.75, 0);
        if (opponent != null) {
            Vec3 op = opponent.position();
            sep = Math.sqrt(sq(op.x - tp.x) + sq(op.z - tp.z));
            axis = Math.atan2(op.z - tp.z, op.x - tp.x);
            wantFocus = new Vec3(tp.x * 0.6 + op.x * 0.4, tp.y * 0.6 + op.y * 0.4 + h * 0.7, tp.z * 0.6 + op.z * 0.4);
        }
        int hurt = t instanceof LivingEntity l ? l.hurtTime : 0;
        if (opponent != null) hurt = Math.max(hurt, opponent.hurtTime);
        boolean impact = hurt > hurtSeen;
        hurtSeen = hurt;
        double mx = t.getX() - t.xo, mz = t.getZ() - t.zo;
        boolean running = opponent == null && mx * mx + mz * mz > 0.01;
        double facing = Math.toRadians((t instanceof LivingEntity l ? l.yBodyRot : t.getYRot()) + 90);

        // No cut in the middle of a dash: the viewer would lose who is who.
        // A hit seen from a far angle: jump in close for it.
        boolean hitCut = impact && opponent != null && (angle == HIGH || angle == CHASE) && angleAge > 25;
        boolean cut = shot != Shot.ACTION || forced >= 0 || (angle == SHOULDER && opponent == null)
                || (rush < 0.4 && (hitCut || angleAge >= angleHold
                || (angleAge > 40 && (angle == CHASE ? opponent != null : running))));
        if (cut) {
            int next;
            if (forced >= 0) next = forced;
            else if (running) next = CHASE;
            else if (opponent == null) next = angle == FRONT ? LOW : angle == LOW ? HIGH : FRONT;
            else if (hitCut) next = angleSeq % 2 == 0 ? LOW : SHOULDER;
            else if (crowd >= 3) next = new int[] {HIGH, LOW, SIDE, SHOULDER, HIGH, FRONT}[angleSeq % 6];
            else next = new int[] {SIDE, LOW, SHOULDER, FRONT, HIGH}[angleSeq % 5];
            if (forced < 0 && shot == Shot.ACTION && next == angle && !running) next = angle == SIDE ? LOW : SIDE;
            if (next == SHOULDER && opponent == null) next = LOW;
            forced = -1;
            angleSeq++;
            double from = placed ? Math.atan2(cam.z - wantFocus.z, cam.x - wantFocus.x) : facing;
            double base;
            if (next == CHASE) base = heading(t) + Math.PI;
            else if (next == FRONT) base = facing + Math.toRadians(angleSeq % 2 == 0 ? 25 : -25);
            else if (next == SIDE && opponent != null) {
                double a = axis + Math.PI / 2, b = axis - Math.PI / 2;
                base = Math.abs(wrap(a - from)) <= Math.abs(wrap(b - from)) ? a : b;
            } else if (next == LOW) {
                // On the ground past the opponent, looking back up at the subject.
                base = (opponent != null ? axis : facing) + Math.toRadians(angleSeq % 2 == 0 ? 40 : -40);
            } else if (next == SHOULDER) {
                base = axis + Math.PI + Math.toRadians(angleSeq % 2 == 0 ? 42 : -42);
            } else base = from + Math.toRadians(70);
            angle = next;
            actYaw = base;
            if (angle == SHOULDER) {
                Vec3 head = tp.add(0, h * 0.95, 0);
                if (blocked(mc, p, head, actionSpot(head, tp, base, sep, crowd))) actYaw = 2 * (axis + Math.PI) - base;
                shoulderOff = wrap(actYaw - axis - Math.PI);
            } else {
                for (double off : ACTION_SIDES) {
                    double yaw = base + Math.toRadians(off);
                    if (!blocked(mc, p, wantFocus, actionSpot(wantFocus, tp, yaw, sep, crowd))) { actYaw = yaw; break; }
                }
            }
            angleAge = 0;
            angleHold = 80 + (angleSeq % 3) * 20;
            shot = Shot.ACTION;
        }
        angleAge++;

        // Inside a shot the camera never stands still: it trails the runner or drifts around the fight.
        double lean = angleSeq % 2 == 0 ? 1 : -1;
        if (angle == CHASE) actYaw = turn(actYaw, heading(t) + Math.PI, 0.1);
        else if (angle == SHOULDER) actYaw = axis + Math.PI + shoulderOff;
        else actYaw += Math.toRadians(angle == HIGH ? 0.3 : angle == LOW ? 0.4 : 0.18) * lean;

        Vec3 pivot = wantFocus;
        if (angle == SHOULDER && opponent != null) {
            // Behind the subject's shoulder, the opponent in the middle of the frame.
            pivot = tp.add(0, h * 0.95, 0);
            wantFocus = opponent.position().add(0, opponent.getBbHeight() * 0.7, 0);
        } else if (angle == LOW) {
            wantFocus = wantFocus.add(0, h * 0.25, 0);
            pivot = wantFocus;
        }
        wantRoll = (angle == LOW ? 6 : angle == SHOULDER ? 2.5 : 0) * lean;
        wantZoom = angle == LOW ? 1.15 : angle == SHOULDER ? 0.9 : 1;
        Vec3 wantCam = actionSpot(pivot, tp, actYaw, sep, crowd);
        BlockHitResult hit = mc.level.clip(new ClipContext(wantFocus, wantCam, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 back = wantFocus.subtract(hit.getLocation());
            double len = back.length();
            wantCam = len > 0.5 ? hit.getLocation().add(back.scale(0.4 / len)) : wantFocus;
        }

        boolean snap = cut || !placed || cam.distanceTo(wantCam) > 24;
        snapNext = false;
        if (snap) {
            cam = wantCam;
            focus = wantFocus;
            placed = true;
        } else {
            // Far behind = catch up harder; a fast subject = turn onto him at once.
            cam = cam.add(wantCam.subtract(cam).scale(Mth.clamp(0.14 + 0.03 * cam.distanceTo(wantCam), 0.14, 0.45)));
            focus = focus.add(wantFocus.subtract(focus).scale(Mth.clamp(0.25 + 0.3 * rush, 0.25, 0.55)));
        }
        apply(p, snap);
    }

    private static Vec3 actionSpot(Vec3 from, Vec3 feet, double yaw, double sep, int crowd) {
        double dist, up;
        switch (angle) {
            case CHASE -> { dist = 4.5; up = -0.3; }
            case FRONT -> { dist = 3.8 + 0.3 * sep; up = -0.5; }
            case SIDE -> { dist = 5 + 0.6 * sep; up = 0.6; }
            case LOW -> { dist = 2.8 + 0.5 * sep; up = -10; }
            case SHOULDER -> { dist = 2.7; up = 0.2; }
            default -> { dist = 7 + 0.5 * sep + Math.min(3, crowd * 0.5); up = 3.5 + 0.3 * sep; }
        }
        // Pull back while the subject is dashing so he cannot leave the frame.
        dist += (angle == SHOULDER ? 1.5 : 4) * rush;
        up += 1.2 * rush;
        Vec3 v = side(from, yaw, dist, up);
        double floor = feet.y + (angle == LOW ? 0.3 : 0.6);
        return v.y < floor ? new Vec3(v.x, floor, v.z) : v;
    }

    /** Stadium camera: stands still on a high point, pans and zooms to follow the action. */
    private static void tower(Minecraft mc, LocalPlayer p, Entity t, List<LivingEntity> near) {
        shot = Shot.TOWER;
        heroTicks = 0;
        Vec3 tp = t.position();
        double sx = tp.x, sy = tp.y, sz = tp.z;
        for (LivingEntity o : near) { sx += o.getX(); sy += o.getY(); sz += o.getZ(); }
        int n = near.size() + 1;
        Vec3 c = new Vec3(sx / n, sy / n, sz / n);
        double r = Math.sqrt(sq(tp.x - c.x) + sq(tp.z - c.z));
        for (LivingEntity o : near) r = Math.max(r, Math.sqrt(sq(o.getX() - c.x) + sq(o.getZ() - c.z)));
        double k = big ? 0.9 : 0.6;
        Vec3 wantFocus = new Vec3(c.x * k + tp.x * (1 - k), c.y * k + tp.y * (1 - k) + 1.0, c.z * k + tp.z * (1 - k));

        double flat = Math.sqrt(sq(cam.x - wantFocus.x) + sq(cam.z - wantFocus.z));
        if (anchored && blocked(mc, p, wantFocus, cam)) blockedTicks++; else blockedTicks = 0;
        boolean move = !anchored || flat > 34 || flat < 5 || blockedTicks > 40;
        snapNext = false;
        if (move) {
            double baseYaw = anchored ? Math.atan2(cam.z - wantFocus.z, cam.x - wantFocus.x) : heading(t) + Math.PI / 2;
            Vec3 pick = null;
            for (double off : TOWER_SIDES) {
                Vec3 cand = side(wantFocus, baseYaw + Math.toRadians(off), 16, 11);
                if (!blocked(mc, p, wantFocus, cand)) { pick = cand; break; }
            }
            if (pick == null) {
                Vec3 cand = side(wantFocus, baseYaw, 16, 11);
                Vec3 at = mc.level.clip(new ClipContext(wantFocus, cand, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getLocation();
                Vec3 back = wantFocus.subtract(at);
                pick = back.length() > 0.5 ? at.add(back.normalize().scale(0.4)) : wantFocus;
            }
            cam = pick;
            focus = wantFocus;
            anchored = placed = true;
            blockedTicks = 0;
        } else {
            focus = focus.add(wantFocus.subtract(focus).scale(0.15));
        }

        double wantFov = Mth.clamp(Math.toDegrees(2 * Math.atan((r + 4.5) / Math.max(1, cam.distanceTo(focus)))), 18, 70);
        fovO = fov;
        fov = move ? wantFov : fov + (wantFov - fov) * 0.06;
        if (move) fovO = fov;
        fovOn = true;
        apply(p, move);
    }

    /** Establishing shot: high over the whole fight, drifting slowly around it. */
    private static void overview(Minecraft mc, LocalPlayer p) {
        shot = Shot.OVERVIEW;
        heroTicks = 0;
        anchored = false;
        boolean fresh = overviewFresh || !placed;
        overviewFresh = false;
        Vec3 wantFocus = fieldCentre.add(0, 1, 0);
        double dist = fieldRadius + 12, up = Mth.clamp(fieldRadius * 0.75 + 10, 18, 60);
        if (fresh) {
            double base = placed ? Math.atan2(cam.z - wantFocus.z, cam.x - wantFocus.x) : 0;
            orbitYaw = base;
            for (double off : TOWER_SIDES) {
                if (!blocked(mc, p, wantFocus, side(wantFocus, base + Math.toRadians(off), dist, up))) {
                    orbitYaw = base + Math.toRadians(off);
                    break;
                }
            }
        }
        orbitYaw += Math.toRadians(0.15);
        Vec3 wantCam = side(wantFocus, orbitYaw, dist, up);
        BlockHitResult hit = mc.level.clip(new ClipContext(wantFocus, wantCam, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        if (hit.getType() == HitResult.Type.BLOCK) {
            Vec3 back = wantFocus.subtract(hit.getLocation());
            double len = back.length();
            wantCam = len > 0.5 ? hit.getLocation().add(back.scale(0.4 / len)) : wantFocus;
        }
        if (fresh) {
            cam = wantCam;
            focus = wantFocus;
            placed = true;
        } else {
            cam = cam.add(wantCam.subtract(cam).scale(0.1));
            focus = focus.add(wantFocus.subtract(focus).scale(0.1));
        }
        double wantFov = Mth.clamp(Math.toDegrees(2 * Math.atan((fieldRadius + 5) / Math.max(1, cam.distanceTo(focus)))), 40, 75);
        fovO = fov;
        fov = fresh ? wantFov : fov + (wantFov - fov) * 0.06;
        if (fresh) fovO = fov;
        fovOn = true;
        snapNext = false;
        apply(p, fresh);
    }

    private static boolean blocked(Minecraft mc, LocalPlayer p, Vec3 from, Vec3 to) {
        return mc.level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.BLOCK;
    }

    @SubscribeEvent
    public static void onFov(ViewportEvent.ComputeFov e) {
        if (!active()) return;
        if (fovOn) e.setFOV(Mth.lerp(e.getPartialTick(), fovO, fov));
        else if (zoom != 1 || zoomO != 1) e.setFOV(e.getFOV() * Mth.lerp(e.getPartialTick(), zoomO, zoom));
    }

    @SubscribeEvent
    public static void onAngles(ViewportEvent.ComputeCameraAngles e) {
        if (!active() || !driven) return;
        double pt = e.getPartialTick();
        // Aim from where the camera is drawn this frame at where the subject is this frame.
        double dx = Mth.lerp(pt, rFocusO.x, rFocus.x) - Mth.lerp(pt, rCamO.x, rCam.x);
        double dy = Mth.lerp(pt, rFocusO.y, rFocus.y) - Mth.lerp(pt, rCamO.y, rCam.y);
        double dz = Mth.lerp(pt, rFocusO.z, rFocus.z) - Mth.lerp(pt, rCamO.z, rCam.z);
        if (dx * dx + dy * dy + dz * dz > 1e-6) {
            e.setYaw((float) Math.toDegrees(Math.atan2(dz, dx)) - 90f);
            e.setPitch((float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        }
        if (roll != 0 || rollO != 0) e.setRoll((float) Mth.lerp(pt, rollO, roll));
    }

    private static void apply(LocalPlayer p, boolean snap) {
        double dx = focus.x - cam.x, dy = focus.y - cam.y, dz = focus.z - cam.z;
        float yawTo = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        float yaw = snap ? yawTo : p.getYRot() + Mth.wrapDegrees(yawTo - p.getYRot());
        double py = cam.y - p.getEyeHeight();

        if (snap) {
            // A cut longer than the server lets a client move in one tick: ask it to move the account.
            if (p.distanceToSqr(cam.x, py, cam.z) > 64) Net.CHANNEL.sendToServer(new Net.Jump(cam.x, py, cam.z));
        } else if (Math.abs(p.getX() - lastX) > 1e-4 || Math.abs(p.getY() - lastY) > 1e-4 || Math.abs(p.getZ() - lastZ) > 1e-4
                || Math.abs(p.getYRot() - lastYaw) > 1e-3 || Math.abs(p.getXRot() - lastPitch) > 1e-3) {
            // The server (a teleport) or the mouse moved the camera since last tick: carry on from where
            // we left it, as if nothing happened.
            jolts++;
            yaw = lastYaw + Mth.wrapDegrees(yawTo - lastYaw);
            p.xo = p.xOld = lastX;
            p.yo = p.yOld = lastY;
            p.zo = p.zOld = lastZ;
            p.yRotO = lastYaw;
            p.xRotO = lastPitch;
            p.yHeadRotO = lastYaw;
        }

        rollO = roll;
        zoomO = zoom;
        roll += (wantRoll - roll) * 0.2;
        zoom += (wantZoom - zoom) * 0.35;
        if (Math.abs(roll) < 0.01 && wantRoll == 0) roll = 0;
        if (Math.abs(zoom - 1) < 0.001 && wantZoom == 1) zoom = 1;
        if (snap) { roll = rollO = wantRoll; zoom = zoomO = wantZoom; cuts++; }
        rCamO = snap ? cam : rCam;
        rFocusO = snap ? focus : rFocus;
        rCam = cam;
        rFocus = focus;
        driven = true;

        p.setPos(cam.x, py, cam.z);
        p.setYRot(yaw);
        p.setXRot(pitch);
        p.setYHeadRot(yaw);
        p.setDeltaMovement(Vec3.ZERO);
        if (snap) {
            p.xo = p.xOld = cam.x;
            p.yo = p.yOld = py;
            p.zo = p.zOld = cam.z;
            p.yRotO = yaw;
            p.xRotO = pitch;
            p.yHeadRotO = yaw;
        }
        lastX = cam.x;
        lastY = py;
        lastZ = cam.z;
        lastYaw = yaw;
        lastPitch = pitch;
    }

    private static Vec3 side(Vec3 from, double yaw, double distance, double up) {
        return from.add(Math.cos(yaw) * distance, up, Math.sin(yaw) * distance);
    }

    private static double heading(Entity t) {
        double mx = t.getX() - t.xo, mz = t.getZ() - t.zo;
        if (mx * mx + mz * mz > 0.0036) return Math.atan2(mz, mx);
        float yaw = t instanceof LivingEntity l ? l.yBodyRot : t.getYRot();
        return Math.toRadians(yaw + 90);
    }

    private static double sq(double v) { return v * v; }

    private static double wrap(double a) {
        a %= Math.PI * 2;
        if (a > Math.PI) a -= Math.PI * 2;
        if (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    private static double turn(double from, double to, double k) {
        return from + wrap(to - from) * k;
    }
}
