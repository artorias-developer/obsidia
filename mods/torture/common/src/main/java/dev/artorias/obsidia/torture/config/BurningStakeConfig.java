package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Settings of the burning stake: breaking ({@link PrisonBreakConfig}) and burning of the prisoner tied to it.
 */
public class BurningStakeConfig extends PrisonBreakConfig {
    /**
     * Lowest allowed {@link #fireDamage}, the fire takes no health.
     */
    public static final float MIN_FIRE_DAMAGE = 0.0F;
    /**
     * Highest allowed {@link #fireDamage}.
     */
    public static final float MAX_FIRE_DAMAGE = 100.0F;
    /**
     * Default {@link #fireDamage}, a heart.
     */
    public static final float DEFAULT_FIRE_DAMAGE = 2.0F;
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
     * Damage of fire to the prisoner each second and to whoever stands in the fire, in health points.
     */
    public float fireDamage = DEFAULT_FIRE_DAMAGE;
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
        this.fireDamage = ModConfig.clamp(this.fireDamage, DEFAULT_FIRE_DAMAGE, MIN_FIRE_DAMAGE, MAX_FIRE_DAMAGE);
        this.igniteDelay = ModConfig.clamp(this.igniteDelay, DEFAULT_IGNITE_DELAY, MIN_IGNITE_DELAY, MAX_IGNITE_DELAY);
    }
}
