package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Settings of the burning stake: breaking ({@link PrisonBreakConfig}) and burning of the prisoner tied to it.
 */
public class BurningStakeConfig extends PrisonBreakConfig {
    /**
     * Lowest allowed {@link #fireDamagePercent}, the fire takes no health.
     */
    public static final float MIN_FIRE_DAMAGE_PERCENT = 0.0F;
    /**
     * Highest allowed {@link #fireDamagePercent}, one hit kills.
     */
    public static final float MAX_FIRE_DAMAGE_PERCENT = 100.0F;
    /**
     * Default {@link #fireDamagePercent}, death after ten hits.
     */
    public static final float DEFAULT_FIRE_DAMAGE_PERCENT = 10.0F;
    /**
     * Lowest allowed {@link #igniteDelay}, the prisoner catches fire right after the stake is lit.
     */
    public static final float MIN_IGNITE_DELAY = 0.0F;
    /**
     * Highest allowed {@link #igniteDelay}.
     */
    public static final float MAX_IGNITE_DELAY = 60.0F;
    /**
     * Default {@link #igniteDelay}.
     */
    public static final float DEFAULT_IGNITE_DELAY = 3.0F;

    /**
     * Damage of fire each second, in percent of the health the prisoner had when it started to burn, or of the maximum
     * health of whoever else stands in the fire.
     */
    public float fireDamagePercent = DEFAULT_FIRE_DAMAGE_PERCENT;
    /**
     * Seconds from lighting the stake until the fire reaches the prisoner.
     */
    public float igniteDelay = DEFAULT_IGNITE_DELAY;

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public BurningStakeConfig() {
    }

    /**
     * Brings every value into its allowed range.
     */
    @Override
    public void validate() {
        super.validate();
        this.fireDamagePercent = ModConfig.clamp(this.fireDamagePercent, DEFAULT_FIRE_DAMAGE_PERCENT, MIN_FIRE_DAMAGE_PERCENT, MAX_FIRE_DAMAGE_PERCENT);
        this.igniteDelay = ModConfig.clamp(this.igniteDelay, DEFAULT_IGNITE_DELAY, MIN_IGNITE_DELAY, MAX_IGNITE_DELAY);
    }
}
