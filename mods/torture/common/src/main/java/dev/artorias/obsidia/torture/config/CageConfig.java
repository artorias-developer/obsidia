package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.torture.capture.Prisons;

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
     * Default {@link #breakHardness}, a minute by bare hand.
     */
    public static final float DEFAULT_BREAK_HARDNESS = 40.0F;

    /**
     * Whether a player outside the cage can break it; creative players always can.
     */
    public boolean breakable = true;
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
     * Returns the hardness breaking uses, also sent to clients.
     *
     * @return {@link #breakHardness}, or {@link Prisons#UNBREAKABLE} when not {@link #breakable}
     */
    public float getHardness() {
        return this.breakable ? this.breakHardness : Prisons.UNBREAKABLE;
    }

    /**
     * Brings every value into its allowed range.
     */
    public void validate() {
        this.breakHardness = ModConfig.clamp(this.breakHardness, DEFAULT_BREAK_HARDNESS, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
    }
}
