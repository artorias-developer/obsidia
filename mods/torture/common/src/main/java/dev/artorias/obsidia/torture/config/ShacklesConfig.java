package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Shackles section of {@link TortureConfig}: how weak a target must be to be shackled and how much the shackles slow
 * it down. Field initializers are the defaults, so values missing from the file keep them. Instances are never changed
 * after they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class ShacklesConfig implements ModConfig {
    /**
     * Lowest allowed {@link #captureHealthPercent}.
     */
    public static final int MIN_CAPTURE_HEALTH_PERCENT = 1;
    /**
     * Highest allowed {@link #captureHealthPercent}.
     */
    public static final int MAX_CAPTURE_HEALTH_PERCENT = 100;
    /**
     * Lowest allowed {@link #shackledSlowdown}, no slowdown.
     */
    public static final int MIN_SHACKLED_SLOWDOWN = 0;
    /**
     * Highest allowed {@link #shackledSlowdown}, a shackled entity cannot walk at all.
     */
    public static final int MAX_SHACKLED_SLOWDOWN = 100;

    /**
     * Highest health of a target that can be shackled, in percent of its maximum health.
     */
    public int captureHealthPercent = 25;
    /**
     * How much slower a shackled entity walks, in percent, read when the shackles are put on.
     */
    public int shackledSlowdown = 30;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public ShacklesConfig() {
    }

    /**
     * Brings every value into its allowed range.
     */
    @Override
    public void validate() {
        this.captureHealthPercent = ModConfig.clamp(this.captureHealthPercent, MIN_CAPTURE_HEALTH_PERCENT, MAX_CAPTURE_HEALTH_PERCENT);
        this.shackledSlowdown = ModConfig.clamp(this.shackledSlowdown, MIN_SHACKLED_SLOWDOWN, MAX_SHACKLED_SLOWDOWN);
    }
}
