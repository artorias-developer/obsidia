package dev.artorias.obsidia.siege.config.base;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import net.minecraft.SharedConstants;

/**
 * Settings of an armed siege weapon, one that reloads and fires or strikes: the common weapon settings of
 * {@link SiegeWeaponConfig}, the reload length and auto reload. An unarmed weapon (the mantlet,
 * {@link SiegeWeaponProperties#armed()} false) never reloads and extends {@link SiegeWeaponConfig} directly, so its
 * section has no reload settings. Its own settings are validated after {@link #validateCommon}, which also validates
 * the reload.
 */
public abstract class ArmedWeaponConfig extends SiegeWeaponConfig {
    /**
     * Lowest allowed {@link #reloadSeconds}.
     */
    public static final float MIN_RELOAD_SECONDS = 0.5F;
    /**
     * Highest allowed {@link #reloadSeconds}.
     */
    public static final float MAX_RELOAD_SECONDS = 60.0F;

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
     * Creates the settings with the defaults of an armed weapon.
     *
     * @param properties tuning of the weapon, whose health, break hardness and reload length are the defaults
     */
    protected ArmedWeaponConfig(SiegeWeaponProperties properties) {
        super(properties);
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
     * Brings the common values and the reload length into their allowed range; values that are not finite numbers
     * fall back to the default.
     *
     * @param defaults a section of the same weapon with default values
     */
    @Override
    protected void validateCommon(SiegeWeaponConfig defaults) {
        super.validateCommon(defaults);
        this.reloadSeconds = ModConfig.clamp(this.reloadSeconds, ((ArmedWeaponConfig) defaults).reloadSeconds, MIN_RELOAD_SECONDS,
                MAX_RELOAD_SECONDS);
    }
}
