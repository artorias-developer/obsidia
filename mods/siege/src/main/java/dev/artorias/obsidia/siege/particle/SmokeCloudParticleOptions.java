package dev.artorias.obsidia.siege.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.artorias.obsidia.siege.registry.ModParticles;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Options of a smoke cloud puff ({@link ModParticles#SMOKE_CLOUD}): its size and how long it lives, both chosen by the
 * cloud that adds it, so the puffs fit the cloud's radius and are gone when the cloud ends.
 *
 * @param size     width of the puff at full size, in blocks
 * @param lifetime life of the puff, in ticks
 */
public record SmokeCloudParticleOptions(float size, int lifetime) implements ParticleOptions {
    /**
     * Codec of the options, for commands.
     */
    public static final MapCodec<SmokeCloudParticleOptions> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.FLOAT.fieldOf("size").forGetter(SmokeCloudParticleOptions::size),
            Codec.INT.fieldOf("lifetime").forGetter(SmokeCloudParticleOptions::lifetime)
    ).apply(instance, SmokeCloudParticleOptions::new));
    /**
     * Network codec of the options.
     */
    public static final StreamCodec<ByteBuf, SmokeCloudParticleOptions> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, SmokeCloudParticleOptions::size,
            ByteBufCodecs.VAR_INT, SmokeCloudParticleOptions::lifetime,
            SmokeCloudParticleOptions::new);

    /**
     * Type of the particle these options belong to.
     *
     * @return {@link ModParticles#SMOKE_CLOUD}
     */
    @Override
    public ParticleType<SmokeCloudParticleOptions> getType() {
        return ModParticles.SMOKE_CLOUD;
    }
}
