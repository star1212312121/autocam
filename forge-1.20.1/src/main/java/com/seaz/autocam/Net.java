package com.seaz.autocam;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public final class Net {
    private Net() {}

    public static final int HERO = 1, TOWER = 2, BIG = 4, ACTION = 8;

    /** What this build of the camera client understands: 2 = overview shot + jump requests. */
    public static final int CLIENT_VERSION = 2;

    private static final String PROTOCOL = "1";
    // Both sides accept a missing channel: only the camera machine needs the mod.
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(AutocamMod.MODID, "main"), () -> PROTOCOL, v -> true, v -> true);

    public static final Set<UUID> CLIENTS = ConcurrentHashMap.newKeySet();
    private static final Map<UUID, Integer> VERSIONS = new ConcurrentHashMap<>();

    public record Hello() {}

    /** entityId < 0 = stop driving the camera. */
    public record ShotMsg(int entityId, int flags) {}

    public record Caps(int version) {}

    /** Whole-field overview shot around a centre. */
    public record FieldMsg(double x, double y, double z, float radius) {}

    /** The camera client cut to a far position; the server moves the account there itself. */
    public record Jump(double x, double y, double z) {}

    public static void init() {
        CHANNEL.registerMessage(0, Hello.class, (m, b) -> {}, b -> new Hello(), Net::onHello,
                Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(1, ShotMsg.class,
                (m, b) -> { b.writeVarInt(m.entityId() + 1); b.writeByte(m.flags()); },
                b -> new ShotMsg(b.readVarInt() - 1, b.readByte()),
                Net::onShot, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(2, Caps.class, (m, b) -> b.writeVarInt(m.version()), b -> new Caps(b.readVarInt()),
                Net::onCaps, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(3, FieldMsg.class,
                (m, b) -> { b.writeDouble(m.x()); b.writeDouble(m.y()); b.writeDouble(m.z()); b.writeFloat(m.radius()); },
                b -> new FieldMsg(b.readDouble(), b.readDouble(), b.readDouble(), b.readFloat()),
                Net::onField, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(4, Jump.class,
                (m, b) -> { b.writeDouble(m.x()); b.writeDouble(m.y()); b.writeDouble(m.z()); },
                b -> new Jump(b.readDouble(), b.readDouble(), b.readDouble()),
                Net::onJump, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void send(ServerPlayer p, int entityId, int flags) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ShotMsg(entityId, flags));
    }

    public static void sendField(ServerPlayer p, double x, double y, double z, float radius) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new FieldMsg(x, y, z, radius));
    }

    public static int version(UUID id) {
        return CLIENTS.contains(id) ? VERSIONS.getOrDefault(id, 1) : 0;
    }

    public static void forget(UUID id) {
        CLIENTS.remove(id);
        VERSIONS.remove(id);
    }

    public static void forgetAll() {
        CLIENTS.clear();
        VERSIONS.clear();
    }

    private static void onHello(Hello m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) CLIENTS.add(sender.getUUID());
        ctx.get().setPacketHandled(true);
    }

    private static void onCaps(Caps m, Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer sender = ctx.get().getSender();
        if (sender != null) VERSIONS.put(sender.getUUID(), m.version());
        ctx.get().setPacketHandled(true);
    }

    private static void onJump(Jump m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null || !sp.isSpectator() || !CLIENTS.contains(sp.getUUID())) return;
            if (!sp.hasPermissions(2) && !Cam.driving(sp.getUUID())) return;
            if (!Double.isFinite(m.x()) || !Double.isFinite(m.y()) || !Double.isFinite(m.z())) return;
            if (sp.distanceToSqr(m.x(), m.y(), m.z()) > 160 * 160) return;
            // Moved quietly: a teleport packet would come back a tick late and tug the picture.
            sp.absMoveTo(m.x(), m.y(), m.z(), sp.getYRot(), sp.getXRot());
            sp.connection.resetPosition();
        });
        ctx.get().setPacketHandled(true);
    }

    private static void onShot(ShotMsg m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.seaz.autocam.client.ClientCam.accept(m.entityId(), m.flags())));
        ctx.get().setPacketHandled(true);
    }

    private static void onField(FieldMsg m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.seaz.autocam.client.ClientCam.acceptField(m.x(), m.y(), m.z(), m.radius())));
        ctx.get().setPacketHandled(true);
    }
}
