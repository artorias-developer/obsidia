package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.CatapultEntity;

/**
 * Catapult section of {@link SiegeConfig}: the common settings of a weapon on wheels ({@link RollingWeaponConfig}), the seat in the
 * cup and the health a thrown player keeps after landing, spread, boulder and fragment damage and crater size. Field initializers are the
 * defaults, so values missing from the file keep them. Instances are never changed after they are applied, see
 * {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class CatapultConfig extends RollingWeaponConfig {
    /**
     * Lowest allowed {@link #landingHealthKept}: the landing kills.
     */
    public static final float MIN_LANDING_HEALTH_KEPT = 0.0F;
    /**
     * Highest allowed {@link #landingHealthKept}: the landing costs nothing.
     */
    public static final float MAX_LANDING_HEALTH_KEPT = 100.0F;

    /**
     * Whether a second player can sit in the cup in place of the boulder and be thrown by the next shot; the players
     * switch seats with the seat keys.
     */
    public boolean cupSeat = true;
    /**
     * Share of their current health a player thrown from the cup keeps after landing, in percent, whatever their armor,
     * enchantments and effects; at 0 the landing kills unless a totem saves them.
     */
    public float landingHealthKept = 50.0F;
    /**
     * Random spread of the boulder direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float boulderInaccuracy = 0.0F;
    /**
     * Damage of a direct hit by a boulder, in health points; the explosion that follows deals its own damage.
     */
    public float boulderDamage = 40.0F;
    /**
     * Damage of a hit by one fragment of a stone bundle, in health points.
     */
    public float fragmentDamage = 10.0F;
    /**
     * Size of the boulder's crater, in percent of the crater TNT leaves at the same spot (width and depth); the
     * explosion's damage to entities is TNT's regardless.
     */
    public float craterSize = 50.0F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public CatapultConfig() {
        super(CatapultEntity.PROPERTIES);
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        CatapultConfig defaults = new CatapultConfig();

        validateCommon(defaults);
        this.boulderInaccuracy = ModConfig.clamp(this.boulderInaccuracy, defaults.boulderInaccuracy, MIN_INACCURACY, MAX_INACCURACY);
        this.boulderDamage = ModConfig.clamp(this.boulderDamage, defaults.boulderDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.fragmentDamage = ModConfig.clamp(this.fragmentDamage, defaults.fragmentDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.craterSize = ModConfig.clamp(this.craterSize, defaults.craterSize, MIN_CRATER_SIZE, MAX_CRATER_SIZE);
        this.landingHealthKept = ModConfig.clamp(this.landingHealthKept, defaults.landingHealthKept, MIN_LANDING_HEALTH_KEPT, MAX_LANDING_HEALTH_KEPT);
    }
}
