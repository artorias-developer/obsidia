package dev.artorias.obsidia.torture.block;

import net.minecraft.util.StringRepresentable;

/**
 * Which of the four blocks of a guillotine a block is: three stacked in the frame, whose lowest one is the main part,
 * and the end of the bench behind it.
 */
public enum GuillotinePart implements StringRepresentable {
    /**
     * Lowest block of the frame with the boards and the basket; the main part.
     */
    BASE("base", 0, 0),
    /**
     * Middle block of the frame with the winch and the lever.
     */
    MIDDLE("middle", 1, 0),
    /**
     * Top block of the frame with the beam.
     */
    TOP("top", 2, 0),
    /**
     * End of the bench behind the frame.
     */
    BENCH("bench", 0, 1);

    private final String name;
    private final int up;
    private final int back;

    /**
     * Creates the part.
     *
     * @param name name in the block state
     * @param up   blocks above the main part
     * @param back blocks behind the main part
     */
    GuillotinePart(String name, int up, int back) {
        this.name = name;
        this.up = up;
        this.back = back;
    }

    /**
     * Returns how many blocks the part stands above the main part.
     *
     * @return 0 to 2
     */
    public int getUp() {
        return this.up;
    }

    /**
     * Returns how many blocks the part stands behind the main part, away from the front.
     *
     * @return 0 or 1
     */
    public int getBack() {
        return this.back;
    }

    /**
     * Returns the name used in block states.
     *
     * @return the name
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
