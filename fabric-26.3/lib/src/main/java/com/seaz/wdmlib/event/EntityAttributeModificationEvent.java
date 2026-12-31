package com.seaz.wdmlib.event;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;

/** More attributes for living things that exist already. Each starts with its own default value. */
public final class EntityAttributeModificationEvent extends Event {

    public void add(EntityType<? extends LivingEntity> type, Holder<Attribute> attribute) {
        FabricDefaultAttributeRegistry.MODIFY.register(context ->
                context.modify(type, (changed, builder) -> builder.add(attribute)));
    }
}
