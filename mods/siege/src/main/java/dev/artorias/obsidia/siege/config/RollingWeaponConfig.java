package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponProperties;
import net.minecraft.SharedConstants;

/**
 * Settings of a siege weapon on wheels, which the gunner rolls with the movement keys: the common weapon settings of
 * {@link SiegeWeaponConfig} and the rolling speed. A weapon section on wheels extends it; its own settings are
 * validated after {@link #validateCommon}, which also validates the speed.
 */
public abstract class RollingWeaponConfig extends SiegeWeaponConfig {
    /**
     * Lowest allowed {@link #rollSpeed}: the weapon stays in place.
     */
    public static final float MIN_ROLL_SPEED = 0.0F;
    /**
     * Highest allowed {@link #rollSpeed}.
     */
    public static final float MAX_ROLL_SPEED = 5.0F;

    /**
     * Speed the gunner rolls the weapon at, in blocks per second.
     */
    public float rollSpeed;

    /**
     * Creates the settings with the defaults of a weapon on wheels.
     *
     * @param properties tuning of the weapon, whose health, break hardness, reload length and rolling speed are the
     *                   defaults
     */
    protected RollingWeaponConfig(SiegeWeaponProperties properties) {
        super(properties);
        this.rollSpeed = properties.rollSpeed() * SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Returns the rolling speed per tick.
     *
     * @return {@link #rollSpeed} in blocks per tick
     */
    public float getRollSpeedPerTick() {
        return this.rollSpeed / SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Brings the common values and the rolling speed into their allowed range; values that are not finite numbers
     * fall back to the default.
     *
     * @param defaults a section of the same weapon with default values
     */
    @Override
    protected void validateCommon(SiegeWeaponConfig defaults) {
        super.validateCommon(defaults);
        this.rollSpeed = ModConfig.clamp(this.rollSpeed, ((RollingWeaponConfig) defaults).rollSpeed, MIN_ROLL_SPEED, MAX_ROLL_SPEED);
    }
}
