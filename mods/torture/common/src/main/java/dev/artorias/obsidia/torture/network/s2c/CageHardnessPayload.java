package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Break hardness of cages on the server, sent once to every player who joins: a client breaking a cage predicts the
 * progress itself, and the server refuses a cage broken faster than its own hardness allows.
 *
 * @param hardness the server's {@code cage.breakHardness}
 */
public record CageHardnessPayload(float hardness) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<CageHardnessPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("cage_hardness"));
    /**
     * Codec of the payload: the hardness.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, CageHardnessPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, CageHardnessPayload::hardness,
            CageHardnessPayload::new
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
