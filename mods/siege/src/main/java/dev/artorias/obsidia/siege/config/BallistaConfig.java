package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.base.ArmedWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;

/**
 * Ballista section of {@link SiegeConfig}: the common settings of an armed weapon ({@link ArmedWeaponConfig}), projectile spread,
 * damage and the entangling of the bola. Field initializers are the defaults, so values missing from the file keep them. Instances are never
 * changed after they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class BallistaConfig extends ArmedWeaponConfig {
    /**
     * Lowest allowed {@link #entangleSlowdown}, in percent.
     */
    public static final float MIN_ENTANGLE_SLOWDOWN = 0.0F;
    /**
     * Highest allowed {@link #entangleSlowdown}, in percent: the entity cannot walk at all.
     */
    public static final float MAX_ENTANGLE_SLOWDOWN = 100.0F;
    /**
     * Shortest allowed {@link #entangleSeconds}.
     */
    public static final int MIN_ENTANGLE_SECONDS = 1;
    /**
     * Longest allowed {@link #entangleSeconds}.
     */
    public static final int MAX_ENTANGLE_SECONDS = 60;

    /**
     * Random spread of the projectile direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float boltInaccuracy = 0.0F;
    /**
     * Damage of a vanilla arrow fired by the ballista, in health points.
     */
    public float arrowDamage = 14.0F;
    /**
     * Damage of a ballista arrow, in health points.
     */
    public float ballistaArrowDamage = 24.0F;
    /**
     * Damage of a bola, in health points.
     */
    public float bolaDamage = 4.0F;
    /**
     * How much an entity entangled by a bola is slowed down on the ground, in percent of its movement speed.
     */
    public float entangleSlowdown = 70.0F;
    /**
     * How long an entity hit by a bola stays entangled, in seconds.
     */
    public int entangleSeconds = 30;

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
        this.bolaDamage = ModConfig.clamp(this.bolaDamage, defaults.bolaDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.entangleSlowdown = ModConfig.clamp(this.entangleSlowdown, defaults.entangleSlowdown, MIN_ENTANGLE_SLOWDOWN, MAX_ENTANGLE_SLOWDOWN);
        this.entangleSeconds = ModConfig.clamp(this.entangleSeconds, MIN_ENTANGLE_SECONDS, MAX_ENTANGLE_SECONDS);
    }
}
