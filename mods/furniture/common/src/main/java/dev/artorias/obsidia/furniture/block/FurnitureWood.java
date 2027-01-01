package dev.artorias.obsidia.furniture.block;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The vanilla trees furniture is made of, in the order of the creative tab. Every piece has a model of its own for each.
 */
public enum FurnitureWood {
    /**
     * Oak.
     */
    OAK("oak", Blocks.OAK_PLANKS),
    /**
     * Spruce.
     */
    SPRUCE("spruce", Blocks.SPRUCE_PLANKS),
    /**
     * Birch.
     */
    BIRCH("birch", Blocks.BIRCH_PLANKS),
    /**
     * Jungle wood.
     */
    JUNGLE("jungle", Blocks.JUNGLE_PLANKS),
    /**
     * Acacia.
     */
    ACACIA("acacia", Blocks.ACACIA_PLANKS),
    /**
     * Dark oak.
     */
    DARK_OAK("dark_oak", Blocks.DARK_OAK_PLANKS),
    /**
     * Mangrove.
     */
    MANGROVE("mangrove", Blocks.MANGROVE_PLANKS),
    /**
     * Cherry.
     */
    CHERRY("cherry", Blocks.CHERRY_PLANKS);

    private final String name;
    private final Block planks;

    /**
     * Creates a wood.
     *
     * @param name   name of the tree in block ids
     * @param planks its planks
     */
    FurnitureWood(String name, Block planks) {
        this.name = name;
        this.planks = planks;
    }

    /**
     * Returns the name of the tree in block ids.
     *
     * @return the name
     */
    public String getName() {
        return this.name;
    }

    /**
     * Returns the planks, which give a piece its sounds and its recipe.
     *
     * @return the planks
     */
    public Block getPlanks() {
        return this.planks;
    }
}
