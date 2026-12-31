package com.seaz.wdmlib.net;

import com.seaz.wdmlib.WdmLib;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;

/** Who gets a message. */
public final class PacketDistributor<T> {

    public static final PacketDistributor<ServerPlayer> PLAYER = new PacketDistributor<>(List::of);

    public static final PacketDistributor<Void> ALL =
            new PacketDistributor<>(nothing -> PlayerLookup.all(WdmLib.server()));

    public static final PacketDistributor<Entity> TRACKING_ENTITY =
            new PacketDistributor<>(PlayerLookup::tracking);

    public static final PacketDistributor<Entity> TRACKING_ENTITY_AND_SELF =
            new PacketDistributor<>(PacketDistributor::trackingAndSelf);

    public static final PacketDistributor<LevelChunk> TRACKING_CHUNK =
            new PacketDistributor<>(chunk -> PlayerLookup.tracking((ServerLevel) chunk.getLevel(), chunk.getPos()));

    public static final PacketDistributor<TargetPoint> NEAR = new PacketDistributor<>(PacketDistributor::around);

    /** Everybody in this dimension who is not farther away than the radius. */
    public record TargetPoint(double x, double y, double z, double radius, ResourceKey<Level> dimension) {
    }

    private final Function<T, Collection<ServerPlayer>> finder;

    private PacketDistributor(Function<T, Collection<ServerPlayer>> finder) {
        this.finder = finder;
    }

    private static Collection<ServerPlayer> around(TargetPoint point) {
        ServerLevel level = WdmLib.server().getLevel(point.dimension());
        return level == null ? List.of() : PlayerLookup.around(level, new Vec3(point.x(), point.y(), point.z()), point.radius());
    }

    private static Collection<ServerPlayer> trackingAndSelf(Entity entity) {
        Set<ServerPlayer> players = new LinkedHashSet<>(PlayerLookup.tracking(entity));

        if (entity instanceof ServerPlayer self) {
            players.add(self);
        }

        return players;
    }

    public PacketTarget with(Supplier<? extends T> input) {
        return () -> finder.apply(input.get());
    }

    public PacketTarget noArg() {
        return () -> finder.apply(null);
    }

    @FunctionalInterface
    public interface PacketTarget {

        Collection<ServerPlayer> players();
    }
}
