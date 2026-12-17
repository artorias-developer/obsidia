package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.torture.capture.Prisons;

/**
 * Settings of the guillotine.
 */
public class GuillotineConfig {
    /**
     * Lowest allowed {@link #breakHardness}; zero would make breaking divide by zero.
     */
    public static final float MIN_BREAK_HARDNESS = 0.1F;
    /**
     * Highest allowed {@link #breakHardness}.
     */
    public static final float MAX_BREAK_HARDNESS = 100.0F;
    /**
     * Default {@link #breakHardness}, the one of the cage.
     */
    public static final float DEFAULT_BREAK_HARDNESS = CageConfig.DEFAULT_BREAK_HARDNESS;

    /**
     * Whether players can break the guillotine; creative players always can.
     */
    public boolean breakable = true;
    /**
     * Block hardness used when a player breaks the guillotine; its prisoner never can.
     */
    public float breakHardness = DEFAULT_BREAK_HARDNESS;

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public GuillotineConfig() {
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
