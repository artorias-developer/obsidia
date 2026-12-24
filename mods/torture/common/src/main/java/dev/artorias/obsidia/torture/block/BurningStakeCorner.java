package dev.artorias.obsidia.torture.block;

import net.minecraft.util.StringRepresentable;

/**
 * Column of a burning stake, one of the four around its post, named as seen from its front: the left ones are clockwise
 * from the front, the front ones on the side the front faces. The lowest block of the front left one is the main part.
 */
public enum BurningStakeCorner implements StringRepresentable {
    /**
     * Front left column, clockwise from the front; its lowest block is the main part.
     */
    FRONT_LEFT("front_left", true, true),
    /**
     * Front right column, counterclockwise from the front.
     */
    FRONT_RIGHT("front_right", true, false),
    /**
     * Back left column.
     */
    BACK_LEFT("back_left", false, true),
    /**
     * Back right column.
     */
    BACK_RIGHT("back_right", false, false);

    private final String name;
    private final boolean front;
    private final boolean left;

    /**
     * Creates a column.
     *
     * @param name  name in block states
     * @param front whether it stands on the front side
     * @param left  whether it stands on the left side
     */
    BurningStakeCorner(String name, boolean front, boolean left) {
        this.name = name;
        this.front = front;
        this.left = left;
    }

    /**
     * Returns the column of a side and a row.
     *
     * @param front whether it stands on the front side
     * @param left  whether it stands on the left side
     * @return the column
     */
    public static BurningStakeCorner of(boolean front, boolean left) {
        if (front)
            return left ? FRONT_LEFT : FRONT_RIGHT;

        return left ? BACK_LEFT : BACK_RIGHT;
    }

    /**
     * Tells whether the column stands on the front side.
     *
     * @return {@code true} for the front columns
     */
    public boolean isFront() {
        return this.front;
    }

    /**
     * Tells whether the column stands on the left side, clockwise from the front.
     *
     * @return {@code true} for the left columns
     */
    public boolean isLeft() {
        return this.left;
    }

    /**
     * Returns the name used in block states.
     *
     * @return the name, such as {@code front_left}
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
