package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.base.RollingConfig;
import dev.artorias.obsidia.siege.config.base.SiegeWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.CloudLadderEntity;
import net.minecraft.SharedConstants;

/**
 * Cloud ladder section of {@link SiegeConfig}: the common settings of {@link SiegeWeaponConfig}, the rolling speed
 * ({@link RollingConfig}) and the speed the ladder changes its length at. The cloud ladder is unarmed, so it has no
 * reload settings. Field initializers are the defaults, so values missing from the file keep them. Instances are never
 * changed after they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class CloudLadderConfig extends SiegeWeaponConfig implements RollingConfig {
    /**
     * Lowest allowed speed of the length change, in blocks per second.
     */
    public static final float MIN_LENGTH_CHANGE_SPEED = 0.1F;
    /**
     * Highest allowed speed of the length change, in blocks per second.
     */
    public static final float MAX_LENGTH_CHANGE_SPEED = 5.0F;

    /**
     * Speed the gunner rolls the cloud ladder at, in blocks per second.
     */
    public float rollSpeed;
    /**
     * Speed the upper part of the ladder slides out and back in at, in blocks per second along the ladder.
     */
    public float lengthChangeSpeed = 0.75F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public CloudLadderConfig() {
        super(CloudLadderEntity.PROPERTIES);
        this.rollSpeed = RollingConfig.defaultRollSpeed(CloudLadderEntity.PROPERTIES);
    }

    /**
     * Returns the speed the gunner rolls the cloud ladder at.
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
     * Returns the speed of the length change per tick.
     *
     * @return {@link #lengthChangeSpeed} in blocks per tick
     */
    public float getLengthChangeSpeedPerTick() {
        return this.lengthChangeSpeed / SharedConstants.TICKS_PER_SECOND;
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        CloudLadderConfig defaults = new CloudLadderConfig();

        validateCommon(defaults);
        this.rollSpeed = RollingConfig.validRollSpeed(this.rollSpeed, defaults.rollSpeed);
        this.lengthChangeSpeed = ModConfig.clamp(this.lengthChangeSpeed, defaults.lengthChangeSpeed, MIN_LENGTH_CHANGE_SPEED,
                MAX_LENGTH_CHANGE_SPEED);
    }
}
