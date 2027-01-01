package dev.artorias.obsidia.furniture.block;

import net.minecraft.world.level.block.Block;

/**
 * Stool of a tree. All stools have the same size.
 *
 * @param wood the tree
 */
public record StoolType(FurnitureWood wood) implements SeatType {
    private static final double HEIGHT = 9.0;
    private static final double INSET = 2.0;

    /**
     * Returns the id path of the block.
     *
     * @return the path, {@code <wood>_stool}
     */
    @Override
    public String getPath() {
        return this.wood.getName() + "_stool";
    }

    /**
     * Returns the planks of the tree.
     *
     * @return the planks
     */
    @Override
    public Block getPlanks() {
        return this.wood.getPlanks();
    }

    /**
     * Returns the height of the seat.
     *
     * @return the height
     */
    @Override
    public double getSeatHeight() {
        return HEIGHT;
    }

    /**
     * Returns the height of the arms.
     *
     * @return always 0, there are none
     */
    @Override
    public double getArmHeight() {
        return 0.0;
    }

    /**
     * Returns the height of the back.
     *
     * @return always 0, there is none
     */
    @Override
    public double getBackHeight() {
        return 0.0;
    }

    /**
     * Returns the distance from the sides of the block.
     *
     * @return the distance
     */
    @Override
    public double getInset() {
        return INSET;
    }
}
