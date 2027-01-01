package dev.artorias.obsidia.furniture.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Armchairs by the vanilla tree they are made of, in the order of the creative tab. Each has a model of its own; sizes are in
 * model pixels.
 */
public enum ArmchairType implements SeatType {
    /**
     * English wainscot chair with a carved arch and a cornice.
     */
    OAK("oak", Blocks.OAK_PLANKS, 9.5, 15.0, 24.5),
    /**
     * Gothic tub chair from Tyrol with rounded rails.
     */
    SPRUCE("spruce", Blocks.SPRUCE_PLANKS, 10.0, 18.0, 18.0),
    /**
     * English chair with rows of turned spindles.
     */
    BIRCH("birch", Blocks.BIRCH_PLANKS, 9.0, 15.5, 24.0),
    /**
     * Glastonbury chair with crossed legs and a leaning back.
     */
    JUNGLE("jungle", Blocks.JUNGLE_PLANKS, 9.5, 15.5, 23.0),
    /**
     * Savonarola chair of bent crossed slats.
     */
    ACACIA("acacia", Blocks.ACACIA_PLANKS, 9.0, 15.0, 21.0),
    /**
     * Gothic throne with a gable, tracery and pinnacles.
     */
    DARK_OAK("dark_oak", Blocks.DARK_OAK_PLANKS, 9.0, 15.5, 30.0),
    /**
     * English turned chair with a lattice of beaded rods.
     */
    MANGROVE("mangrove", Blocks.MANGROVE_PLANKS, 9.5, 16.0, 26.0),
    /**
     * French caquetoire with a narrow tall back.
     */
    CHERRY("cherry", Blocks.CHERRY_PLANKS, 9.5, 15.0, 27.0);

    private final String wood;
    private final Block planks;
    private final double seatHeight;
    private final double armHeight;
    private final double backHeight;

    /**
     * Creates a type.
     *
     * @param wood       name of the tree in the block id
     * @param planks     its planks
     * @param seatHeight height of the seat
     * @param armHeight  height of the arms
     * @param backHeight height of the back
     */
    ArmchairType(String wood, Block planks, double seatHeight, double armHeight, double backHeight) {
        this.wood = wood;
        this.planks = planks;
        this.seatHeight = seatHeight;
        this.armHeight = armHeight;
        this.backHeight = backHeight;
    }

    /**
     * Returns the id path of the block.
     *
     * @return the path, {@code <wood>_armchair}
     */
    @Override
    public String getPath() {
        return this.wood + "_armchair";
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
     * @return the height
     */
    @Override
    public double getArmHeight() {
        return this.armHeight;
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
     * @return always 0, an armchair fills the block
     */
    @Override
    public double getInset() {
        return 0.0;
    }
}
