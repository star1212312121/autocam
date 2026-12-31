package com.seaz.wdmlib.event;

import java.util.Collection;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;

/** Everything a dead one leaves behind, before it is in the world. Things can be taken out or added. */
public final class LivingDropsEvent extends LivingEvent {

    private final DamageSource source;
    private final Collection<ItemEntity> drops;

    public LivingDropsEvent(LivingEntity entity, DamageSource source, Collection<ItemEntity> drops) {
        super(entity);
        this.source = source;
        this.drops = drops;
    }

    public DamageSource getSource() {
        return source;
    }

    public Collection<ItemEntity> getDrops() {
        return drops;
    }
}
