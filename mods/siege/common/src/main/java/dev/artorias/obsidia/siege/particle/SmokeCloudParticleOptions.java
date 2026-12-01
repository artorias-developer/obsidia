package dev.artorias.obsidia.siege.particle;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import dev.artorias.obsidia.siege.registry.ModParticles;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;

import java.util.Locale;

/**
 * Options of a smoke cloud puff ({@link ModParticles#SMOKE_CLOUD}): its size and how long it lives, both chosen by the
 * cloud that adds it, so the puffs fit the cloud's radius and are gone when the cloud ends.
 *
 * @param size     width of the puff at full size, in blocks
 * @param lifetime life of the puff, in ticks
 */
public record SmokeCloudParticleOptions(float size, int lifetime) implements ParticleOptions {
    /**
     * Codec of the options, for saved data.
     */
    public static final Codec<SmokeCloudParticleOptions> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("size").forGetter(SmokeCloudParticleOptions::size),
            Codec.INT.fieldOf("lifetime").forGetter(SmokeCloudParticleOptions::lifetime)
    ).apply(instance, SmokeCloudParticleOptions::new));
    /**
     * Reader of the options from commands ({@code <size> <lifetime>}) and packets.
     */
    @SuppressWarnings("deprecation")
    public static final ParticleOptions.Deserializer<SmokeCloudParticleOptions> DESERIALIZER = new Deserializer();

    /**
     * Type of the particle these options belong to.
     *
     * @return {@link ModParticles#SMOKE_CLOUD}
     */
    @Override
    public ParticleType<SmokeCloudParticleOptions> getType() {
        return ModParticles.SMOKE_CLOUD;
    }

    /**
     * Writes the options for the clients: the size and the lifetime.
     *
     * @param buf data to send
     */
    @Override
    public void writeToNetwork(FriendlyByteBuf buf) {
        buf.writeFloat(this.size);
        buf.writeVarInt(this.lifetime);
    }

    /**
     * Writes the options as a command would take them.
     *
     * @return the particle id followed by the size and the lifetime
     */
    @Override
    public String writeToString() {
        return String.format(Locale.ROOT, "%s %.2f %d", BuiltInRegistries.PARTICLE_TYPE.getKey(getType()), this.size,
                this.lifetime);
    }

    /**
     * Reader of the options from commands and packets; the particle options of this version are read through it.
     */
    @SuppressWarnings("deprecation")
    private static final class Deserializer implements ParticleOptions.Deserializer<SmokeCloudParticleOptions> {
        /**
         * Creates the reader; the only instance is {@link #DESERIALIZER}.
         */
        private Deserializer() {
        }

        /**
         * Reads the size and the lifetime typed after the particle id.
         *
         * @param type   particle type, unused
         * @param reader command reader positioned after the particle id
         * @return the options
         * @throws CommandSyntaxException if a value is missing or malformed
         */
        @Override
        public SmokeCloudParticleOptions fromCommand(ParticleType<SmokeCloudParticleOptions> type, StringReader reader)
                throws CommandSyntaxException {
            reader.expect(' ');
            float size = reader.readFloat();
            reader.expect(' ');
            int lifetime = reader.readInt();

            return new SmokeCloudParticleOptions(size, lifetime);
        }

        /**
         * Reads the options written by {@link SmokeCloudParticleOptions#writeToNetwork(FriendlyByteBuf)}.
         *
         * @param type particle type, unused
         * @param buf  received data
         * @return the options
         */
        @Override
        public SmokeCloudParticleOptions fromNetwork(ParticleType<SmokeCloudParticleOptions> type, FriendlyByteBuf buf) {
            return new SmokeCloudParticleOptions(buf.readFloat(), buf.readVarInt());
        }
    }
}
