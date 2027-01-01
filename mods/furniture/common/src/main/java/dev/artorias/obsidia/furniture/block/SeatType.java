package dev.artorias.obsidia.furniture.block;

import net.minecraft.world.level.block.Block;

/**
 * Kind of a piece of furniture one player sits on. Sizes are in model pixels and have to match the model.
 */
public interface SeatType {
    /**
     * Returns the id path of the block.
     *
     * @return the path
     */
    String getPath();

    /**
     * Returns the planks, which give the seat its sounds and its recipe.
     *
     * @return the planks
     */
    Block getPlanks();

    /**
     * Returns the height of the seat.
     *
     * @return the height
     */
    double getSeatHeight();

    /**
     * Returns the height of the arms.
     *
     * @return the height, 0 without arms
     */
    double getArmHeight();

    /**
     * Returns the height of the back.
     *
     * @return the height, 0 without a back
     */
    double getBackHeight();

    /**
     * Returns how far the seat stays away from the sides of the block.
     *
     * @return the distance
     */
    double getInset();
}
