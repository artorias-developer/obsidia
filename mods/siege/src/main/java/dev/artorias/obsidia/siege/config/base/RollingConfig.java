package dev.artorias.obsidia.siege.config.base;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;
import net.minecraft.SharedConstants;

/**
 * Rolling speed of a siege weapon section on wheels, which the gunner rolls with the movement keys, armed
 * ({@link RollingWeaponConfig}) or not (the mantlet). The section keeps the speed in blocks per second in its own
 * {@code rollSpeed} field, so the file has it beside the other settings of the weapon; the weapon and the settings
 * screen reach it through this interface.
 */
public interface RollingConfig {
    /**
     * Lowest allowed rolling speed: the weapon stays in place.
     */
    float MIN_ROLL_SPEED = 0.0F;
    /**
     * Highest allowed rolling speed, in blocks per second.
     */
    float MAX_ROLL_SPEED = 5.0F;

    /**
     * Returns the speed the gunner rolls the weapon at.
     *
     * @return speed in blocks per second
     */
    float getRollSpeed();

    /**
     * Changes the rolling speed; only the settings screen calls it, on its copy of the settings.
     *
     * @param blocksPerSecond new speed in blocks per second
     */
    void setRollSpeed(float blocksPerSecond);

    /**
     * Returns the rolling speed per tick.
     *
     * @return {@link #getRollSpeed()} in blocks per tick
     */
    default float getRollSpeedPerTick() {
        return getRollSpeed() / SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Returns the default rolling speed of a weapon.
     *
     * @param properties tuning of the weapon, whose rolling speed is the default
     * @return the default speed in blocks per second
     */
    static float defaultRollSpeed(SiegeWeaponProperties properties) {
        return properties.rollSpeed() * SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Brings a rolling speed into its allowed range; a value that is not a finite number falls back to the default.
     *
     * @param value    speed read from the file, in blocks per second
     * @param fallback default speed of the weapon, in blocks per second
     * @return the speed to use
     */
    static float validRollSpeed(float value, float fallback) {
        return ModConfig.clamp(value, fallback, MIN_ROLL_SPEED, MAX_ROLL_SPEED);
    }
}
