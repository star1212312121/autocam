package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.seaz.wdmlib.event.EntityTeleportEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(TeleportRandomlyConsumeEffect.class)
public abstract class ChorusFruitMixin {

    @WrapOperation(method = "apply", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;randomTeleport(DDDZLnet/minecraft/tags/TagKey;)Z"))
    private boolean wdmlib$teleport(LivingEntity entity, double x, double y, double z, boolean particles,
                                    TagKey<Block> notInto, Operation<Boolean> original) {
        return !MinecraftForge.EVENT_BUS.post(new EntityTeleportEvent(entity, x, y, z))
                && original.call(entity, x, y, z, particles, notInto);
    }
}
