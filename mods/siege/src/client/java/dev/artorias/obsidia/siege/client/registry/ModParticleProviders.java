package dev.artorias.obsidia.siege.client.registry;

import dev.artorias.obsidia.siege.client.render.particle.SmokeCloudParticle;
import dev.artorias.obsidia.siege.registry.ModParticles;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;

/**
 * Client registry of the providers of the mod's particle types.
 */
public final class ModParticleProviders {
    /**
     * Prevents instantiation; the class only holds the static registration.
     */
    private ModParticleProviders() {
    }

    /**
     * Registers a provider for every mod particle type: the smoke cloud puff.
     */
    public static void init() {
        ParticleFactoryRegistry.getInstance().register(ModParticles.SMOKE_CLOUD, SmokeCloudParticle.Provider::new);
    }
}
