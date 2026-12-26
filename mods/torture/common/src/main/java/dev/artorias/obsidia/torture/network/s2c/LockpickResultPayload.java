package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.FriendlyByteBuf;

/**
 * The server's answer to a picker's action ({@code Lockpicking}).
 *
 * @param result the result, an ordinal of {@link Result}
 * @param value  how far the lock turns for {@link Result#REACH}, the pick's wear in ticks for {@link Result#RESET}
 */
public record LockpickResultPayload(byte result, float value) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<LockpickResultPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("lockpick_result"),
            buf -> new LockpickResultPayload(buf.readByte(), buf.readFloat()));

    /**
     * Creates the payload of a result.
     *
     * @param result the result
     * @param value  how far the lock turns or the pick's wear
     */
    public LockpickResultPayload(Result result, float value) {
        this((byte) result.ordinal(), value);
    }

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
        buf.writeByte(this.result);
        buf.writeFloat(this.value);
    }

    /**
     * Returns the result.
     *
     * @return the result, or {@link Result#CLOSED} for an unknown ordinal
     */
    public Result getResult() {
        Result[] results = Result.values();

        return this.result >= 0 && this.result < results.length ? results[this.result] : Result.CLOSED;
    }

    /**
     * Results of an action.
     */
    public enum Result {
        /**
         * The turn started; the lock turns as far as the reach.
         */
        REACH,
        /**
         * The turn ended without effect; the lock springs back and the pick keeps its wear.
         */
        RESET,
        /**
         * The pick broke; picking goes on with the next one.
         */
        BROKE,
        /**
         * The last pick broke; picking ends.
         */
        BROKE_LAST,
        /**
         * The lock opened; picking ends.
         */
        OPENED,
        /**
         * The lock can no longer be picked; picking ends.
         */
        CLOSED,
        /**
         * Picking worn shackles on a prisoner or in an inventory started; the client opens the screen.
         */
        STARTED
    }
}
