package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Break hardness of cages on the server, sent once to every player who joins: a client breaking a cage predicts the
 * progress itself, and the server refuses a cage broken faster than its own hardness allows.
 *
 * @param hardness the server's {@code cage.breakHardness}
 */
public record CageHardnessPayload(float hardness) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<CageHardnessPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("cage_hardness"),
            buf -> new CageHardnessPayload(buf.readFloat()));

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public PayloadType<?> type() {
        return TYPE;
    }

    /**
     * Writes the data of the payload.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeFloat(this.hardness);
    }
}
