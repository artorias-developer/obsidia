package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Break hardness of cages, pillories, guillotines, gallows, burning stakes and iron maidens on the server, empty and
 * occupied, sent once to every player who joins: a client breaking one predicts the progress itself, and the server
 * refuses a block broken faster than its own hardness allows.
 *
 * @param cage         the server's {@code cage} hardnesses
 * @param pillory      the server's {@code pillory} hardnesses
 * @param guillotine   the server's {@code guillotine} hardnesses
 * @param gallows      the server's {@code gallows} hardnesses
 * @param burningStake the server's {@code burningStake} hardnesses
 * @param ironMaiden   the server's {@code ironMaiden} hardnesses
 */
public record PrisonHardnessPayload(BreakHardness cage, BreakHardness pillory, BreakHardness guillotine,
                                    BreakHardness gallows, BreakHardness burningStake, BreakHardness ironMaiden) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<PrisonHardnessPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("prison_hardness"),
            buf -> new PrisonHardnessPayload(BreakHardness.read(buf), BreakHardness.read(buf), BreakHardness.read(buf), BreakHardness.read(buf),
                    BreakHardness.read(buf), BreakHardness.read(buf)));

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
        this.cage.write(buf);
        this.pillory.write(buf);
        this.guillotine.write(buf);
        this.gallows.write(buf);
        this.burningStake.write(buf);
        this.ironMaiden.write(buf);
    }
}
