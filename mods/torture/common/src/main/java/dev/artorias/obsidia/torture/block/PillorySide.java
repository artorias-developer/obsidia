package dev.artorias.obsidia.torture.block;

import net.minecraft.util.StringRepresentable;

/**
 * Which of the two columns of a pillory a block is, seen by the prisoner in it, who looks the way the pillory faces.
 */
public enum PillorySide implements StringRepresentable {
    /**
     * Left column, with the hinge of the upper board; its lower block is the main part.
     */
    LEFT("left"),
    /**
     * Right column, with the lock.
     */
    RIGHT("right");

    private final String name;

    /**
     * Creates the side.
     *
     * @param name name in the block state
     */
    PillorySide(String name) {
        this.name = name;
    }

    /**
     * Returns the other column.
     *
     * @return the opposite side
     */
    public PillorySide getOpposite() {
        return this == LEFT ? RIGHT : LEFT;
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
