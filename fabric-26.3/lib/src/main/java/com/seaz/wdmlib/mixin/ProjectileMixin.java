package com.seaz.wdmlib.mixin;

import com.seaz.wdmlib.event.MinecraftForge;
import com.seaz.wdmlib.event.ProjectileImpactEvent;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
public abstract class ProjectileMixin {

    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void wdmlib$impact(HitResult hit, CallbackInfoReturnable<ProjectileDeflection> callback) {
        ProjectileImpactEvent event = new ProjectileImpactEvent((Projectile) (Object) this, hit);
        MinecraftForge.EVENT_BUS.post(event);

        if (event.getImpactResult() == ProjectileImpactEvent.ImpactResult.SKIP_ENTITY
                && hit.getType() == HitResult.Type.ENTITY) {
            callback.setReturnValue(ProjectileDeflection.NONE);
        }
    }
}
