package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.base.RollingWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.MultiBarrelCannonEntity;

/**
 * Multi-barrel cannon section of {@link SiegeConfig}: the common settings of a weapon on wheels
 * ({@link RollingWeaponConfig}), recoil, and the spread and damage of its small cannon balls. Field
 * initializers are the defaults, so values missing from the file keep them. Instances are never changed after they are
 * applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class MultiBarrelCannonConfig extends RollingWeaponConfig {
    /**
     * Random spread of the small ball direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float ballInaccuracy = 0.0F;
    /**
     * Damage of a hit by a small cannon ball, in health points.
     */
    public float ballDamage = 12.0F;
    /**
     * How far every shot pushes the multi-barrel cannon back, in blocks.
     */
    public float recoilDistance = (float) MultiBarrelCannonEntity.PROPERTIES.recoilDistance();

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public MultiBarrelCannonConfig() {
        super(MultiBarrelCannonEntity.PROPERTIES);
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        MultiBarrelCannonConfig defaults = new MultiBarrelCannonConfig();

        validateCommon(defaults);
        this.ballInaccuracy = ModConfig.clamp(this.ballInaccuracy, defaults.ballInaccuracy, MIN_INACCURACY, MAX_INACCURACY);
        this.ballDamage = ModConfig.clamp(this.ballDamage, defaults.ballDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.recoilDistance = ModConfig.clamp(this.recoilDistance, defaults.recoilDistance, CannonConfig.MIN_RECOIL_DISTANCE,
                CannonConfig.MAX_RECOIL_DISTANCE);
    }
}
