package dev.artorias.obsidia.siege.config.base;

import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;

/**
 * Settings of an armed siege weapon on wheels, which the gunner rolls with the movement keys: the settings of
 * {@link ArmedWeaponConfig} and the rolling speed ({@link RollingConfig}). An armed weapon section on wheels extends
 * it; its own settings are validated after {@link #validateCommon}, which also validates the speed.
 */
public abstract class RollingWeaponConfig extends ArmedWeaponConfig implements RollingConfig {
    /**
     * Speed the gunner rolls the weapon at, in blocks per second.
     */
    public float rollSpeed;

    /**
     * Creates the settings with the defaults of an armed weapon on wheels.
     *
     * @param properties tuning of the weapon, whose health, break hardness, reload length and rolling speed are the
     *                   defaults
     */
    protected RollingWeaponConfig(SiegeWeaponProperties properties) {
        super(properties);
        this.rollSpeed = RollingConfig.defaultRollSpeed(properties);
    }

    /**
     * Returns the speed the gunner rolls the weapon at.
     *
     * @return {@link #rollSpeed} in blocks per second
     */
    @Override
    public float getRollSpeed() {
        return this.rollSpeed;
    }

    /**
     * Changes the rolling speed; only the settings screen calls it, on its copy of the settings.
     *
     * @param blocksPerSecond new {@link #rollSpeed} in blocks per second
     */
    @Override
    public void setRollSpeed(float blocksPerSecond) {
        this.rollSpeed = blocksPerSecond;
    }

    /**
     * Brings the common values, the reload length and the rolling speed into their allowed range; values that are not
     * finite numbers fall back to the default.
     *
     * @param defaults a section of the same weapon with default values
     */
    @Override
    protected void validateCommon(SiegeWeaponConfig defaults) {
        super.validateCommon(defaults);
        this.rollSpeed = RollingConfig.validRollSpeed(this.rollSpeed, ((RollingWeaponConfig) defaults).rollSpeed);
    }
}
