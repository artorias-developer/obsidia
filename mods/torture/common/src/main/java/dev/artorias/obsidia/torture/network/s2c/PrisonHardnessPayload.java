package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Break hardness of cages, pillories and guillotines on the server, sent once to every player who joins: a client breaking one
 * predicts the progress itself, and the server refuses a block broken faster than its own hardness allows.
 *
 * @param cage       the server's {@code cage.breakHardness}, or -1 when {@code cage.breakable} is off
 * @param pillory    the server's {@code pillory.breakHardness}, or -1 when {@code pillory.breakable} is off
 * @param guillotine the server's {@code guillotine.breakHardness}, or -1 when {@code guillotine.breakable} is off
 */
public record PrisonHardnessPayload(float cage, float pillory, float guillotine) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<PrisonHardnessPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("prison_hardness"),
            buf -> new PrisonHardnessPayload(buf.readFloat(), buf.readFloat(), buf.readFloat()));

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
        buf.writeFloat(this.cage);
        buf.writeFloat(this.pillory);
        buf.writeFloat(this.guillotine);
    }
}
