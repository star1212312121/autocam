package com.seaz.wdmlib.event;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;

public abstract class PlayerEvent extends Event {

    private final Player player;

    protected PlayerEvent(Player player) {
        this.player = player;
    }

    public Player getEntity() {
        return player;
    }

    public static final class PlayerLoggedInEvent extends PlayerEvent {

        public PlayerLoggedInEvent(Player player) {
            super(player);
        }
    }

    public static final class PlayerLoggedOutEvent extends PlayerEvent {

        public PlayerLoggedOutEvent(Player player) {
            super(player);
        }
    }

    /** Server side: after an item from the ground has gone into the inventory. */
    public static final class ItemPickupEvent extends PlayerEvent {

        private final ItemEntity original;
        private final ItemStack stack;

        public ItemPickupEvent(Player player, ItemEntity original, ItemStack stack) {
            super(player);
            this.original = original;
            this.stack = stack;
        }

        /** What was picked up, which may be less than what lay there. */
        public ItemStack getStack() {
            return stack;
        }

        public ItemEntity getOriginalEntity() {
            return original;
        }
    }

    public static final class PlayerRespawnEvent extends PlayerEvent {

        private final boolean endConquered;

        public PlayerRespawnEvent(Player player, boolean endConquered) {
            super(player);
            this.endConquered = endConquered;
        }

        public boolean isEndConquered() {
            return endConquered;
        }
    }

    public static final class PlayerChangedDimensionEvent extends PlayerEvent {

        private final ResourceKey<Level> from;
        private final ResourceKey<Level> to;

        public PlayerChangedDimensionEvent(Player player, ResourceKey<Level> from, ResourceKey<Level> to) {
            super(player);
            this.from = from;
            this.to = to;
        }

        public ResourceKey<Level> getFrom() {
            return from;
        }

        public ResourceKey<Level> getTo() {
            return to;
        }
    }

    /** The new player gets its values from the old one, after a death or on the way back from the End. */
    public static final class Clone extends PlayerEvent {

        private final Player original;
        private final boolean wasDeath;

        public Clone(Player player, Player original, boolean wasDeath) {
            super(player);
            this.original = original;
            this.wasDeath = wasDeath;
        }

        public Player getOriginal() {
            return original;
        }

        public boolean isWasDeath() {
            return wasDeath;
        }
    }

    /** The player starts to see an entity. */
    public static final class StartTracking extends PlayerEvent {

        private final Entity target;

        public StartTracking(Player player, Entity target) {
            super(player);
            this.target = target;
        }

        public Entity getTarget() {
            return target;
        }
    }

    public static final class StopTracking extends PlayerEvent {

        private final Entity target;

        public StopTracking(Player player, Entity target) {
            super(player);
            this.target = target;
        }

        public Entity getTarget() {
            return target;
        }
    }

    /** Before the change; canceled the player stays in the old mode. */
    public static final class PlayerChangeGameModeEvent extends PlayerEvent {

        private final GameType current;
        private final GameType next;

        public PlayerChangeGameModeEvent(Player player, GameType current, GameType next) {
            super(player);
            this.current = current;
            this.next = next;
        }

        public GameType getCurrentGameMode() {
            return current;
        }

        public GameType getNewGameMode() {
            return next;
        }
    }
}
