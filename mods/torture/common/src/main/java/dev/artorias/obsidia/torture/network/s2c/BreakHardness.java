package dev.artorias.obsidia.torture.network.s2c;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Break hardness of one kind of prison block on the server, part of {@link PrisonHardnessPayload}.
 *
 * @param empty    hardness while nobody is held in the block, or -1 when it cannot be broken
 * @param occupied hardness while someone is held in the block, or -1 when it cannot be broken
 */
public record BreakHardness(float empty, float occupied) {
    /**
     * Codec of the two hardnesses.
     */
    public static final StreamCodec<ByteBuf, BreakHardness> CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, BreakHardness::empty,
            ByteBufCodecs.FLOAT, BreakHardness::occupied,
            BreakHardness::new
    );

    /**
     * Returns the hardness for the state of the block.
     *
     * @param occupied whether someone is held in the block
     * @return {@link #occupied} or {@link #empty}
     */
    public float get(boolean occupied) {
        return occupied ? this.occupied : this.empty;
    }
}
