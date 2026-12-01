package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.base.RollingWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.CatapultEntity;

/**
 * Catapult section of {@link SiegeConfig}: the common settings of a weapon on wheels ({@link RollingWeaponConfig}), the seat in the
 * cup and the health a thrown player keeps after landing, spread, boulder, fragment and fire pot damage, the radius
 * the fragments land in, the fire radius of a fire pot, crater size and the number and lifetime of the bees a beehive
 * releases. Field
 * initializers are the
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
     * Smallest allowed {@link #fireRadius}, in blocks.
     */
    public static final int MIN_FIRE_RADIUS = 1;
    /**
     * Smallest allowed {@link #beeCount}.
     */
    public static final int MIN_BEE_COUNT = 1;
    /**
     * Largest allowed {@link #beeCount}.
     */
    public static final int MAX_BEE_COUNT = 6;
    /**
     * Shortest allowed {@link #beeLifetimeSeconds}.
     */
    public static final int MIN_BEE_LIFETIME_SECONDS = 1;
    /**
     * Longest allowed {@link #beeLifetimeSeconds}.
     */
    public static final int MAX_BEE_LIFETIME_SECONDS = 180;
    /**
     * Smallest allowed {@link #fragmentRadius}, in blocks.
     */
    public static final float MIN_FRAGMENT_RADIUS = 1.0F;
    /**
     * Largest allowed {@link #fragmentRadius}, in blocks.
     */
    public static final float MAX_FRAGMENT_RADIUS = 8.0F;
    /**
     * Largest allowed {@link #fireRadius}, in blocks.
     */
    public static final int MAX_FIRE_RADIUS = 8;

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
    public float boulderDamage = 35.0F;
    /**
     * Damage of a hit by one fragment of a stone bundle, in health points.
     */
    public float fragmentDamage = 10.0F;
    /**
     * Radius of the area the fragments of a stone bundle land in around the bundle's own landing point, in blocks, on
     * level ground and without air drag.
     */
    public float fragmentRadius = 4.0F;
    /**
     * Damage of a direct hit by a fire pot, in health points; the fire it sets deals its own damage.
     */
    public float firePotDamage = 10.0F;
    /**
     * Radius of the ground a fire pot splashes and sets on fire, in blocks.
     */
    public int fireRadius = 3;
    /**
     * Damage of a direct hit by a beehive, in health points; the bees it releases deal their own damage.
     */
    public float beehiveDamage = 10.0F;
    /**
     * Number of angry vanilla bees a beehive releases where it breaks.
     */
    public int beeCount = 3;
    /**
     * How long a bee released by a beehive lives, in seconds, counted from when it is loaded; a bee that has stung
     * may die earlier, as in vanilla.
     */
    public int beeLifetimeSeconds = 60;
    /**
     * Number of blocks the boulder's explosion breaks: the ones closest to its centre among those TNT would break at
     * the same spot, never more than TNT; the explosion's damage to entities is TNT's regardless.
     */
    public int craterBlocks = 12;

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
        this.fragmentRadius = ModConfig.clamp(this.fragmentRadius, defaults.fragmentRadius, MIN_FRAGMENT_RADIUS, MAX_FRAGMENT_RADIUS);
        this.firePotDamage = ModConfig.clamp(this.firePotDamage, defaults.firePotDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.fireRadius = ModConfig.clamp(this.fireRadius, MIN_FIRE_RADIUS, MAX_FIRE_RADIUS);
        this.beehiveDamage = ModConfig.clamp(this.beehiveDamage, defaults.beehiveDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.beeCount = ModConfig.clamp(this.beeCount, MIN_BEE_COUNT, MAX_BEE_COUNT);
        this.beeLifetimeSeconds = ModConfig.clamp(this.beeLifetimeSeconds, MIN_BEE_LIFETIME_SECONDS, MAX_BEE_LIFETIME_SECONDS);
        this.craterBlocks = ModConfig.clamp(this.craterBlocks, MIN_CRATER_BLOCKS, MAX_CRATER_BLOCKS);
        this.landingHealthKept = ModConfig.clamp(this.landingHealthKept, defaults.landingHealthKept, MIN_LANDING_HEALTH_KEPT, MAX_LANDING_HEALTH_KEPT);
    }
}
