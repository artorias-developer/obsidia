package dev.artorias.obsidia.torture.block;

import net.minecraft.util.StringRepresentable;

/**
 * Column of a gallows, named as seen from its front, like the bones of its model: the left one, clockwise from the front,
 * holds the post of a single gallows and the main part, the right one stands beside it.
 */
public enum GallowsColumn implements StringRepresentable {
    /**
     * Left column as seen from the front, clockwise from the front; its lowest block is the main part.
     */
    LEFT("left"),
    /**
     * Right column as seen from the front, counterclockwise from the front.
     */
    RIGHT("right");

    private final String name;

    /**
     * Creates a column.
     *
     * @param name name in block states
     */
    GallowsColumn(String name) {
        this.name = name;
    }

    /**
     * Returns the other column.
     *
     * @return the column beside this one
     */
    public GallowsColumn getOpposite() {
        return this == LEFT ? RIGHT : LEFT;
    }

    /**
     * Returns the name used in block states.
     *
     * @return {@code left} or {@code right}
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
