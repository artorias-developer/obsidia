package dev.artorias.obsidia.torture.config;

import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Whip section of {@link TortureConfig}. Instances are never changed after they are applied, see
 * {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class WhipConfig implements ModConfig {
    /**
     * Lowest allowed {@link #damage}, the whip hits as usual but takes no health.
     */
    public static final float MIN_DAMAGE = 0.0F;
    /**
     * Highest allowed {@link #damage}.
     */
    public static final float MAX_DAMAGE = 100.0F;
    /**
     * Default {@link #damage}, half a heart.
     */
    public static final float DEFAULT_DAMAGE = 1.0F;

    /**
     * Damage of a fully charged hit of a player, read for every hit.
     */
    public float damage = DEFAULT_DAMAGE;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public WhipConfig() {
    }

    /**
     * Brings every value into its allowed range.
     */
    @Override
    public void validate() {
        this.damage = ModConfig.clamp(this.damage, DEFAULT_DAMAGE, MIN_DAMAGE, MAX_DAMAGE);
    }
}
