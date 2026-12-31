package com.seaz.wdmlib.event;

import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.HitResult;

/** Something shot or thrown is about to hit, on either side. */
public final class ProjectileImpactEvent extends Event {

    public enum ImpactResult {
        DEFAULT,
        SKIP_ENTITY
    }

    private final Projectile projectile;
    private final HitResult hit;
    private ImpactResult result = ImpactResult.DEFAULT;

    public ProjectileImpactEvent(Projectile projectile, HitResult hit) {
        this.projectile = projectile;
        this.hit = hit;
    }

    public Projectile getProjectile() {
        return projectile;
    }

    public HitResult getRayTraceResult() {
        return hit;
    }

    /** SKIP_ENTITY lets it fly on through whoever it met; it stops at the edge for one tick. */
    public void setImpactResult(ImpactResult result) {
        this.result = result;
    }

    public ImpactResult getImpactResult() {
        return result;
    }
}
