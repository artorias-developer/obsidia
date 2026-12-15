package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Settings of the ground cage.
 */
public class CageConfig {
    /**
     * Lowest allowed {@link #breakHardness}; zero would make breaking divide by zero.
     */
    public static final float MIN_BREAK_HARDNESS = 0.1F;
    /**
     * Highest allowed {@link #breakHardness}.
     */
    public static final float MAX_BREAK_HARDNESS = 100.0F;
    /**
     * Default {@link #breakHardness}, the hardness of iron bars.
     */
    public static final float DEFAULT_BREAK_HARDNESS = 5.0F;

    /**
     * Block hardness used when a player outside the cage breaks it; a player inside never can.
     */
    public float breakHardness = DEFAULT_BREAK_HARDNESS;

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public CageConfig() {
    }

    /**
     * Brings every value into its allowed range.
     */
    public void validate() {
        this.breakHardness = ModConfig.clamp(this.breakHardness, DEFAULT_BREAK_HARDNESS, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
    }
}
