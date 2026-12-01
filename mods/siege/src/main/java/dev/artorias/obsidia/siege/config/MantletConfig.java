package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.siege.config.base.RollingConfig;
import dev.artorias.obsidia.siege.config.base.SiegeWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.MantletEntity;

/**
 * Mantlet section of {@link SiegeConfig}: the common settings of {@link SiegeWeaponConfig} and the rolling speed
 * ({@link RollingConfig}). The mantlet is unarmed, so it has no reload settings. Field initializers are the defaults,
 * so values missing from the file keep them. Instances are never changed after they are applied, see
 * {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class MantletConfig extends SiegeWeaponConfig implements RollingConfig {
    /**
     * Speed the gunner rolls the mantlet at, in blocks per second.
     */
    public float rollSpeed;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public MantletConfig() {
        super(MantletEntity.PROPERTIES);
        this.rollSpeed = RollingConfig.defaultRollSpeed(MantletEntity.PROPERTIES);
    }

    /**
     * Returns the speed the gunner rolls the mantlet at.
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
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        MantletConfig defaults = new MantletConfig();

        validateCommon(defaults);
        this.rollSpeed = RollingConfig.validRollSpeed(this.rollSpeed, defaults.rollSpeed);
    }
}
