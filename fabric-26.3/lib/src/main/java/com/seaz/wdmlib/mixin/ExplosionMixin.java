package com.seaz.wdmlib.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.seaz.wdmlib.event.ExplosionEvent;
import com.seaz.wdmlib.event.MinecraftForge;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerExplosion.class)
public abstract class ExplosionMixin {

    @Shadow
    @Final
    private ServerLevel level;

    @Shadow
    @Final
    private DamageSource damageSource;

    @ModifyExpressionValue(method = "hurtEntities", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerLevel;getEntities(Lnet/minecraft/world/entity/Entity;"
                    + "Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<Entity> wdmlib$detonate(List<Entity> found) {
        if (!MinecraftForge.EVENT_BUS.wants(ExplosionEvent.Detonate.class)) {
            return found;
        }

        List<Entity> entities = new ArrayList<>(found);
        MinecraftForge.EVENT_BUS.post(new ExplosionEvent.Detonate(level, damageSource, entities));
        return entities;
    }
}
