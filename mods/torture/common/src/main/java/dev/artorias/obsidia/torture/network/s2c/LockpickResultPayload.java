package dev.artorias.obsidia.torture.network.s2c;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The server's answer to a picker's action ({@code Lockpicking}).
 *
 * @param result the result, an ordinal of {@link Result}
 * @param value  how far the lock turns for {@link Result#REACH}, the pick's wear in ticks for {@link Result#RESET}
 */
public record LockpickResultPayload(byte result, float value) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<LockpickResultPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("lockpick_result"));
    /**
     * Codec of the payload: the result and the value.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, LockpickResultPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, LockpickResultPayload::result,
            ByteBufCodecs.FLOAT, LockpickResultPayload::value,
            LockpickResultPayload::new
    );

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
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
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
