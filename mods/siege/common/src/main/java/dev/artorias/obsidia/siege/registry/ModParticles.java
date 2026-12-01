package dev.artorias.obsidia.siege.registry;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.particle.SmokeCloudParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Registry of the mod's particle types. Their providers are registered on the client.
 */
public final class ModParticles {
    /**
     * Puff of the dense smoke of a smoke cloud
     * ({@link dev.artorias.obsidia.siege.entity.CannonSmokeCloudEntity}), with its size and life in
     * {@link SmokeCloudParticleOptions}. Always spawned, whatever the distance to the camera and the particle setting,
     * so the cloud looks the same to every player.
     */
    public static final ParticleType<SmokeCloudParticleOptions> SMOKE_CLOUD = ObsidiaSiege.REGISTRAR.register(BuiltInRegistries.PARTICLE_TYPE,
            "smoke_cloud", ObsidiaPlatform.INSTANCE.particleType(true, SmokeCloudParticleOptions.CODEC, SmokeCloudParticleOptions.DESERIALIZER));

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModParticles() {
    }

    /**
     * Registers the particle types; called once from the mod initializer.
     */
    public static void init() {
    }
}
