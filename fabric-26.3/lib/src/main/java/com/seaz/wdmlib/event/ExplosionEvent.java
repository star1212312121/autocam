package com.seaz.wdmlib.event;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;

/** Something blows up; only on the server. */
public abstract class ExplosionEvent extends Event {

    private final ServerLevel level;
    private final DamageSource source;

    protected ExplosionEvent(ServerLevel level, DamageSource source) {
        this.level = level;
        this.source = source;
    }

    public ServerLevel getLevel() {
        return level;
    }

    /** its entity = who is to blame */
    public DamageSource getDamageSource() {
        return source;
    }

    /** Who will be hurt and pushed; the list can be changed. */
    public static final class Detonate extends ExplosionEvent {

        private final List<Entity> entities;

        public Detonate(ServerLevel level, DamageSource source, List<Entity> entities) {
            super(level, source);
            this.entities = entities;
        }

        public List<Entity> getAffectedEntities() {
            return entities;
        }
    }
}
