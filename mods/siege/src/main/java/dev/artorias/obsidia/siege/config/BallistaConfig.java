package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;

/**
 * Ballista section of {@link SiegeConfig}: the common weapon settings of {@link SiegeWeaponConfig}, projectile spread
 * and damage. Field initializers are the defaults, so values missing from the file keep them. Instances are never
 * changed after they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class BallistaConfig extends SiegeWeaponConfig {
    /**
     * Random spread of the projectile direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float boltInaccuracy = 0.0F;
    /**
     * Damage of a vanilla arrow fired by the ballista, in health points.
     */
    public float arrowDamage = 18.0F;
    /**
     * Damage of a ballista arrow, in health points.
     */
    public float ballistaArrowDamage = 36.0F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public BallistaConfig() {
        super(BallistaEntity.PROPERTIES);
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        BallistaConfig defaults = new BallistaConfig();

        validateCommon(defaults);
        this.boltInaccuracy = ModConfig.clamp(this.boltInaccuracy, defaults.boltInaccuracy, MIN_INACCURACY, MAX_INACCURACY);
        this.arrowDamage = ModConfig.clamp(this.arrowDamage, defaults.arrowDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.ballistaArrowDamage = ModConfig.clamp(this.ballistaArrowDamage, defaults.ballistaArrowDamage, MIN_DAMAGE, MAX_DAMAGE);
    }
}
