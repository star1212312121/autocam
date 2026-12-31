package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** The two hands trade what they hold. */
public abstract class LivingSwapItemsEvent extends LivingEvent {

    protected LivingSwapItemsEvent(LivingEntity entity) {
        super(entity);
    }

    /** A player pressed the key for it; only on the server. */
    public static final class Hands extends LivingSwapItemsEvent {

        private final ItemStack toMainHand;
        private final ItemStack toOffHand;

        public Hands(LivingEntity entity) {
            super(entity);
            this.toMainHand = entity.getOffhandItem();
            this.toOffHand = entity.getMainHandItem();
        }

        public ItemStack getItemSwappedToMainHand() {
            return toMainHand;
        }

        public ItemStack getItemSwappedToOffHand() {
            return toOffHand;
        }
    }
}
