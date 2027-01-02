package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Settings of the gallows: breaking ({@link PrisonBreakConfig}) and choking of a hanged prisoner.
 */
public class GallowsConfig extends PrisonBreakConfig {
    /**
     * Lowest allowed {@link #chokeDamagePercent}, choking takes no health.
     */
    public static final float MIN_CHOKE_DAMAGE_PERCENT = 0.0F;
    /**
     * Highest allowed {@link #chokeDamagePercent}, one hit kills.
     */
    public static final float MAX_CHOKE_DAMAGE_PERCENT = 100.0F;
    /**
     * Default {@link #chokeDamagePercent}, death after ten hits.
     */
    public static final float DEFAULT_CHOKE_DAMAGE_PERCENT = 10.0F;
    /**
     * Lowest allowed {@link #chokeDelay}, choking starts right after the kick.
     */
    public static final float MIN_CHOKE_DELAY = 0.0F;
    /**
     * Highest allowed {@link #chokeDelay}.
     */
    public static final float MAX_CHOKE_DELAY = 60.0F;
    /**
     * Default {@link #chokeDelay}.
     */
    public static final float DEFAULT_CHOKE_DELAY = 3.0F;

    /**
     * Damage of one hit of choking, once a second, in percent of the health the hanged prisoner had when it
     * started to choke.
     */
    public float chokeDamagePercent = DEFAULT_CHOKE_DAMAGE_PERCENT;
    /**
     * Seconds from the kick of the stool until the hanged prisoner starts to choke.
     */
    public float chokeDelay = DEFAULT_CHOKE_DELAY;

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public GallowsConfig() {
    }

    /**
     * Brings every value into its allowed range.
     */
    @Override
    public void validate() {
        super.validate();
        this.chokeDamagePercent = ModConfig.clamp(this.chokeDamagePercent, DEFAULT_CHOKE_DAMAGE_PERCENT, MIN_CHOKE_DAMAGE_PERCENT,
                MAX_CHOKE_DAMAGE_PERCENT);
        this.chokeDelay = ModConfig.clamp(this.chokeDelay, DEFAULT_CHOKE_DELAY, MIN_CHOKE_DELAY, MAX_CHOKE_DELAY);
    }
}
