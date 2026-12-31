package com.seaz.wdmlib.client.event;

import com.seaz.wdmlib.event.Event;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.particle.v1.ParticleProviderRegistry;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;

public final class RegisterParticleProvidersEvent extends Event {

    public <T extends ParticleOptions> void registerSpriteSet(ParticleType<T> type,
                                                              Function<SpriteSet, ParticleProvider<T>> maker) {
        ParticleProviderRegistry.getInstance().register(type, maker::apply);
    }

    public <T extends ParticleOptions> void registerSpecial(ParticleType<T> type, ParticleProvider<T> provider) {
        ParticleProviderRegistry.getInstance().register(type, provider);
    }
}
