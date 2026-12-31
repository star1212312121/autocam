package com.seaz.wdmlib.event;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

public abstract class BlockEvent extends Event {

    private final Level level;
    private final BlockPos pos;
    private final BlockState state;

    protected BlockEvent(Level level, BlockPos pos, BlockState state) {
        this.level = level;
        this.pos = pos;
        this.state = state;
    }

    public Level getLevel() {
        return level;
    }

    public BlockPos getPos() {
        return pos;
    }

    public BlockState getState() {
        return state;
    }

    /** A player is about to break a block; only on the server. */
    public static final class BreakEvent extends BlockEvent {

        private final Player player;

        public BreakEvent(Level level, BlockPos pos, BlockState state, Player player) {
            super(level, pos, state);
            this.player = player;
        }

        public Player getPlayer() {
            return player;
        }
    }

    /**
     * An entity has placed a block from its hand, and what was in the item is already in the block; only on the server.
     * Canceled: what was there before comes back.
     */
    public static final class EntityPlaceEvent extends BlockEvent {

        private final Entity entity;

        public EntityPlaceEvent(Level level, BlockPos pos, BlockState placed, Entity entity) {
            super(level, pos, placed);
            this.entity = entity;
        }

        public Entity getEntity() {
            return entity;
        }
    }
}
