package dev.artorias.obsidia.siege.config;

import net.minecraft.SharedConstants;
import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponProperties;

/**
 * Settings every siege weapon section of {@link SiegeConfig} has: durability, break hardness, reload length and auto
 * reload. A weapon section extends it with its own settings and validates them after {@link #validateCommon}; the
 * weapon reads these through {@code SiegeWeaponEntity.getConfig()}. Field initializers are the defaults, taken from the
 * weapon's {@link SiegeWeaponProperties}, so values missing from the file keep them. Instances are never changed after
 * they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public abstract class SiegeWeaponConfig implements ModConfig {
    /**
     * Lowest allowed {@link #maxHealth}.
     */
    public static final float MIN_MAX_HEALTH = 1.0F;
    /**
     * Highest allowed {@link #maxHealth}.
     */
    public static final float MAX_MAX_HEALTH = 1000.0F;
    /**
     * Lowest allowed {@link #breakHardness}; zero would make breaking divide by zero.
     */
    public static final float MIN_BREAK_HARDNESS = 0.1F;
    /**
     * Highest allowed {@link #breakHardness}.
     */
    public static final float MAX_BREAK_HARDNESS = 100.0F;
    /**
     * Lowest allowed {@link #reloadSeconds}.
     */
    public static final float MIN_RELOAD_SECONDS = 0.5F;
    /**
     * Highest allowed {@link #reloadSeconds}.
     */
    public static final float MAX_RELOAD_SECONDS = 60.0F;
    /**
     * Lowest allowed projectile spread.
     */
    public static final float MIN_INACCURACY = 0.0F;
    /**
     * Highest allowed projectile spread.
     */
    public static final float MAX_INACCURACY = 10.0F;
    /**
     * Lowest allowed damage.
     */
    public static final float MIN_DAMAGE = 0.0F;
    /**
     * Highest allowed damage.
     */
    public static final float MAX_DAMAGE = 1000.0F;
    /**
     * Lowest allowed crater size of an exploding projectile: the explosion breaks no blocks.
     */
    public static final float MIN_CRATER_SIZE = 0.0F;
    /**
     * Highest allowed crater size of an exploding projectile: the crater of TNT; the projectile never breaks more.
     */
    public static final float MAX_CRATER_SIZE = 100.0F;

    /**
     * Health points of the weapon; 2 points are one heart in the HUD.
     */
    public float maxHealth;
    /**
     * Block-like hardness for breaking by holding the attack key (oak planks are 2).
     */
    public float breakHardness;
    /**
     * Length of the reload in seconds, rounded to whole ticks; the reload animation is played faster or slower to match.
     */
    public float reloadSeconds;
    /**
     * Whether the weapon starts reloading by itself whenever it is unloaded and a player operates it, after every shot
     * and when mounted; otherwise the gunner reloads with the reload key.
     */
    public boolean autoReload = false;

    /**
     * Creates the common settings with the defaults of a weapon.
     *
     * @param properties tuning of the weapon, whose health, break hardness and reload length are the defaults
     */
    protected SiegeWeaponConfig(SiegeWeaponProperties properties) {
        this.maxHealth = properties.maxHealth();
        this.breakHardness = properties.breakHardness();
        this.reloadSeconds = (float) properties.reloadTicks() / SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Returns the reload length in whole ticks.
     *
     * @return {@link #reloadSeconds} rounded to ticks, at least 1
     */
    public int getReloadTicks() {
        return Math.max(1, Math.round(this.reloadSeconds * SharedConstants.TICKS_PER_SECOND));
    }

    /**
     * Brings the common values into their allowed range; values that are not finite numbers fall back to the default.
     * Called first by every section's {@link #validate()}.
     *
     * @param defaults a section of the same weapon with default values
     */
    protected void validateCommon(SiegeWeaponConfig defaults) {
        this.maxHealth = ModConfig.clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
        this.breakHardness = ModConfig.clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.reloadSeconds = ModConfig.clamp(this.reloadSeconds, defaults.reloadSeconds, MIN_RELOAD_SECONDS, MAX_RELOAD_SECONDS);
    }
}
