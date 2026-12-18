package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Break hardness of cages, pillories, guillotines and gallows on the server, empty and occupied, sent once to every player
 * who joins: a client breaking one predicts the progress itself, and the server refuses a block broken faster than its
 * own hardness allows.
 *
 * @param cage       the server's {@code cage} hardnesses
 * @param pillory    the server's {@code pillory} hardnesses
 * @param guillotine the server's {@code guillotine} hardnesses
 * @param gallows    the server's {@code gallows} hardnesses
 */
public record PrisonHardnessPayload(BreakHardness cage, BreakHardness pillory, BreakHardness guillotine,
                                    BreakHardness gallows) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<PrisonHardnessPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("prison_hardness"));
    /**
     * Codec of the payload: the hardnesses of the four blocks.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, PrisonHardnessPayload> CODEC = StreamCodec.composite(
            BreakHardness.CODEC, PrisonHardnessPayload::cage,
            BreakHardness.CODEC, PrisonHardnessPayload::pillory,
            BreakHardness.CODEC, PrisonHardnessPayload::guillotine,
            BreakHardness.CODEC, PrisonHardnessPayload::gallows,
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
