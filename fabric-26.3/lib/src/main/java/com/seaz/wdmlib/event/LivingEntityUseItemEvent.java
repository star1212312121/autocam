package com.seaz.wdmlib.event;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/** Eating, drinking and the like. */
public abstract class LivingEntityUseItemEvent extends LivingEvent {

    private final ItemStack item;

    protected LivingEntityUseItemEvent(LivingEntity entity, ItemStack item) {
        super(entity);
        this.item = item;
    }

    public ItemStack getItem() {
        return item;
    }

    /** The entity begins; on both sides. Canceled: it does not. */
    public static final class Start extends LivingEntityUseItemEvent {

        public Start(LivingEntity entity, ItemStack item) {
            super(entity, item);
        }
    }

    /** It was used up; {@link #getItem} is a copy from before that. */
    public static final class Finish extends LivingEntityUseItemEvent {

        private ItemStack result;

        public Finish(LivingEntity entity, ItemStack item, ItemStack result) {
            super(entity, item);
            this.result = result;
        }

        public ItemStack getResultStack() {
            return result;
        }

        public void setResultStack(ItemStack result) {
            this.result = result;
        }
    }
}
