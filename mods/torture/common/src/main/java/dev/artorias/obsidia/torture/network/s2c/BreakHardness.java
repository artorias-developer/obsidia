package dev.artorias.obsidia.torture.network.s2c;

import net.minecraft.network.FriendlyByteBuf;

/**
 * Break hardness of one kind of prison block on the server, part of {@link PrisonHardnessPayload}.
 *
 * @param empty    hardness while nobody is held in the block, or -1 when it cannot be broken
 * @param occupied hardness while someone is held in the block, or -1 when it cannot be broken
 */
public record BreakHardness(float empty, float occupied) {
    /**
     * Reads the two hardnesses.
     *
     * @param buf buffer to read from
     * @return the hardnesses
     */
    public static BreakHardness read(FriendlyByteBuf buf) {
        return new BreakHardness(buf.readFloat(), buf.readFloat());
    }

    /**
     * Writes the two hardnesses.
     *
     * @param buf buffer to write into
     */
    public void write(FriendlyByteBuf buf) {
        buf.writeFloat(this.empty);
        buf.writeFloat(this.occupied);
    }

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
