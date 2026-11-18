package dev.artorias.obsidia.core.api;

/**
 * Units of Blockbench models shared by every Obsidia mod, so model sizes written in model pixels are converted to
 * blocks in one place.
 */
public final class ModelUnits {
    /**
     * Number of model pixels in one block.
     */
    public static final double PIXELS_PER_BLOCK = 16.0;

    /**
     * Prevents instantiation; the class only holds constants.
     */
    private ModelUnits() {
    }
}
