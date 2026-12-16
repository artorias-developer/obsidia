package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Break hardness of cages and pillories on the server, sent once to every player who joins: a client breaking one
 * predicts the progress itself, and the server refuses a block broken faster than its own hardness allows.
 *
 * @param cage    the server's {@code cage.breakHardness}, or -1 when {@code cage.breakable} is off
 * @param pillory the server's {@code pillory.breakHardness}, or -1 when {@code pillory.breakable} is off
 */
public record PrisonHardnessPayload(float cage, float pillory) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<PrisonHardnessPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("prison_hardness"));
    /**
     * Codec of the payload: the two hardnesses.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, PrisonHardnessPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, PrisonHardnessPayload::cage,
            ByteBufCodecs.FLOAT, PrisonHardnessPayload::pillory,
            PrisonHardnessPayload::new
    );

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
