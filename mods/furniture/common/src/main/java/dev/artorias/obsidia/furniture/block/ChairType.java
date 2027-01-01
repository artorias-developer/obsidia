package dev.artorias.obsidia.furniture.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Chairs without arms by the vanilla tree they are made of, in the order of the creative tab. Each has a model of its own; sizes are in
 * model pixels.
 */
public enum ChairType implements SeatType {
    /**
     * Yorkshire chair with two arched carved rails.
     */
    OAK("oak", Blocks.OAK_PLANKS, 9.0, 24.0),
    /**
     * Heavy ladder-back chair with three shaped rails.
     */
    SPRUCE("spruce", Blocks.SPRUCE_PLANKS, 9.5, 23.5),
    /**
     * Yorkshire chair with an arcade in the back.
     */
    BIRCH("birch", Blocks.BIRCH_PLANKS, 9.0, 24.0),
    /**
     * Glastonbury chair with crossed legs and two carved arches.
     */
    JUNGLE("jungle", Blocks.JUNGLE_PLANKS, 9.5, 24.5),
    /**
     * Italian chair with framed carved panels.
     */
    ACACIA("acacia", Blocks.ACACIA_PLANKS, 9.5, 25.0),
    /**
     * Gothic chair with open tracery and pinnacles.
     */
    DARK_OAK("dark_oak", Blocks.DARK_OAK_PLANKS, 9.5, 25.0),
    /**
     * Lancashire chair with a carved panel and a scalloped top.
     */
    MANGROVE("mangrove", Blocks.MANGROVE_PLANKS, 9.0, 23.5),
    /**
     * High English chair with a narrow carved panel.
     */
    CHERRY("cherry", Blocks.CHERRY_PLANKS, 9.0, 24.5);

    private static final double INSET = 1.5;

    private final String wood;
    private final Block planks;
    private final double seatHeight;
    private final double backHeight;

    /**
     * Creates a type.
     *
     * @param wood       name of the tree in the block id
     * @param planks     its planks
     * @param seatHeight height of the seat
     * @param backHeight height of the back
     */
    ChairType(String wood, Block planks, double seatHeight, double backHeight) {
        this.wood = wood;
        this.planks = planks;
        this.seatHeight = seatHeight;
        this.backHeight = backHeight;
    }

    /**
     * Returns the id path of the block.
     *
     * @return the path, {@code <wood>_chair}
     */
    @Override
    public String getPath() {
        return this.wood + "_chair";
    }

    /**
     * Returns the planks of the tree.
     *
     * @return the planks
     */
    @Override
    public Block getPlanks() {
        return this.planks;
    }

    /**
     * Returns the height of the seat.
     *
     * @return the height
     */
    @Override
    public double getSeatHeight() {
        return this.seatHeight;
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
     * @return the height
     */
    @Override
    public double getBackHeight() {
        return this.backHeight;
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
