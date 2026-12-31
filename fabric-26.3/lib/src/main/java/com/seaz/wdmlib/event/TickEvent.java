package com.seaz.wdmlib.event;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public abstract class TickEvent extends Event {

    public enum Phase {
        START,
        END
    }

    public final Phase phase;

    protected TickEvent(Phase phase) {
        this.phase = phase;
    }

    public static final class ServerTickEvent extends TickEvent {

        private final MinecraftServer server;

        public ServerTickEvent(Phase phase, MinecraftServer server) {
            super(phase);
            this.server = server;
        }

        public MinecraftServer getServer() {
            return server;
        }
    }

    /** On both sides, for every player that ticks there. */
    public static final class PlayerTickEvent extends TickEvent {

        public final Player player;

        public PlayerTickEvent(Phase phase, Player player) {
            super(phase);
            this.player = player;
        }
    }

    /** Only the levels of the server. */
    public static final class LevelTickEvent extends TickEvent {

        public final Level level;

        public LevelTickEvent(Phase phase, Level level) {
            super(phase);
            this.level = level;
        }
    }

    public static final class ClientTickEvent extends TickEvent {

        public ClientTickEvent(Phase phase) {
            super(phase);
        }
    }

    /** Before and after every picture. */
    public static final class RenderTickEvent extends TickEvent {

        public final float renderTickTime;

        public RenderTickEvent(Phase phase, float renderTickTime) {
            super(phase);
            this.renderTickTime = renderTickTime;
        }
    }
}
