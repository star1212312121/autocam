package com.seaz.wdmlib.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** A click of a player, on both sides. Canceled on the client it still reaches the server. */
public abstract class PlayerInteractEvent extends PlayerEvent {

    private final InteractionHand hand;
    private final BlockPos pos;
    private InteractionResult cancellationResult = InteractionResult.PASS;

    protected PlayerInteractEvent(Player player, InteractionHand hand, BlockPos pos) {
        super(player);
        this.hand = hand;
        this.pos = pos;
    }

    public InteractionHand getHand() {
        return hand;
    }

    public ItemStack getItemStack() {
        return getEntity().getItemInHand(hand);
    }

    public BlockPos getPos() {
        return pos;
    }

    public Level getLevel() {
        return getEntity().level();
    }

    public InteractionResult getCancellationResult() {
        return cancellationResult;
    }

    public void setCancellationResult(InteractionResult result) {
        cancellationResult = result;
    }

    public static final class EntityInteract extends PlayerInteractEvent {

        private final Entity target;
        private boolean itemInstead;

        public EntityInteract(Player player, InteractionHand hand, Entity target) {
            super(player, hand, target.blockPosition());
            this.target = target;
        }

        public Entity getTarget() {
            return target;
        }

        /** The entity is left alone, and the game goes on with the item in the hand as if nothing were in front. */
        public void useItemInstead() {
            setCanceled(true);
            itemInstead = true;
        }

        boolean wantsItemInstead() {
            return itemInstead;
        }
    }

    public static final class RightClickItem extends PlayerInteractEvent {

        public RightClickItem(Player player, InteractionHand hand) {
            super(player, hand, player.blockPosition());
        }
    }

    /** Nothing in the hand and nothing in reach. Only on the client. */
    public static final class RightClickEmpty extends PlayerInteractEvent {

        public RightClickEmpty(Player player, InteractionHand hand) {
            super(player, hand, player.blockPosition());
        }
    }

    public static final class RightClickBlock extends PlayerInteractEvent {

        /** Every player is one, see PlayerMixin. */
        public interface Clicking {

            void wdmlib$setClick(Result block, Result item);

            Result wdmlib$useBlock();

            Result wdmlib$useItem();
        }

        private final BlockHitResult hit;
        private Result useBlock = Result.DEFAULT;
        private Result useItem = Result.DEFAULT;

        public RightClickBlock(Player player, InteractionHand hand, BlockHitResult hit) {
            super(player, hand, hit.getBlockPos());
            this.hit = hit;
        }

        public BlockHitResult getHitVec() {
            return hit;
        }

        public Direction getFace() {
            return hit.getDirection();
        }

        public Result getUseBlock() {
            return useBlock;
        }

        /**
         * ALLOW: the block is asked even if the player sneaks with something in hand. DENY: the block is not asked,
         * only the item is used.
         */
        public void setUseBlock(Result useBlock) {
            this.useBlock = useBlock;
        }

        public Result getUseItem() {
            return useItem;
        }

        /** DENY: the item is not used on the block. */
        public void setUseItem(Result useItem) {
            this.useItem = useItem;
        }

        /** Neither the block nor the item may do anything. */
        boolean isNothingLeft() {
            boolean emptyHands = getEntity().getMainHandItem().isEmpty() && getEntity().getOffhandItem().isEmpty();
            return useBlock == Result.DENY && (useItem == Result.DENY || emptyHands);
        }

        void remember() {
            ((Clicking) getEntity()).wdmlib$setClick(useBlock, useItem);
        }

        /** Whether the block is passed over in the click that is being worked on; {@code sneaking}: what the game says. */
        public static boolean skipsBlock(Player player, boolean sneaking) {
            return switch (((Clicking) player).wdmlib$useBlock()) {
                case ALLOW -> false;
                case DENY -> true;
                case DEFAULT -> sneaking;
            };
        }

        public static boolean skipsItem(Player player) {
            return ((Clicking) player).wdmlib$useItem() == Result.DENY;
        }
    }

    public static final class LeftClickBlock extends PlayerInteractEvent {

        private final Direction face;

        public LeftClickBlock(Player player, InteractionHand hand, BlockPos pos, Direction face) {
            super(player, hand, pos);
            this.face = face;
        }

        public Direction getFace() {
            return face;
        }
    }
}
