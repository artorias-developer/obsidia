package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.CatapultEntity;

/**
 * Catapult section of {@link SiegeConfig}: durability, reload length and auto reload, the seat in the cup and the
 * health a thrown player keeps after landing, the boulder speed of the weakest
 * and the strongest throw (each throw picks the speed in between that lands on the crosshair), spread, damage and crater size. Field initializers are the defaults, so values missing from
 * the file keep them. Instances are never changed after they are applied, see
 * {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class CatapultConfig implements ModConfig {
    /**
     * Lowest allowed {@link #landingHealthKept}: the landing kills.
     */
    public static final float MIN_LANDING_HEALTH_KEPT = 0.0F;
    /**
     * Highest allowed {@link #landingHealthKept}: the landing costs nothing.
     */
    public static final float MAX_LANDING_HEALTH_KEPT = 100.0F;
    /**
     * Lowest allowed {@link #maxHealth}.
     */
    public static final float MIN_MAX_HEALTH = 1.0F;
    /**
     * Highest allowed {@link #maxHealth}.
     */
    public static final float MAX_MAX_HEALTH = 1000.0F;
    /**
     * Lowest allowed {@link #breakHardness}; zero would make breaking divide by zero.
     */
    public static final float MIN_BREAK_HARDNESS = 0.1F;
    /**
     * Highest allowed {@link #breakHardness}.
     */
    public static final float MAX_BREAK_HARDNESS = 100.0F;
    /**
     * Lowest allowed {@link #reloadSeconds}.
     */
    public static final float MIN_RELOAD_SECONDS = 0.5F;
    /**
     * Highest allowed {@link #reloadSeconds}.
     */
    public static final float MAX_RELOAD_SECONDS = 60.0F;
    /**
     * Lowest allowed {@link #minBoulderSpeed} and {@link #maxBoulderSpeed}; damage is divided by the speed, so it
     * cannot be zero.
     */
    public static final float MIN_BOULDER_SPEED = 0.2F;
    /**
     * Highest allowed {@link #minBoulderSpeed} and {@link #maxBoulderSpeed}.
     */
    public static final float MAX_BOULDER_SPEED = 10.0F;
    /**
     * Lowest allowed {@link #boulderInaccuracy}.
     */
    public static final float MIN_BOULDER_INACCURACY = 0.0F;
    /**
     * Highest allowed {@link #boulderInaccuracy}.
     */
    public static final float MAX_BOULDER_INACCURACY = 10.0F;
    /**
     * Lowest allowed {@link #boulderDamage}.
     */
    public static final float MIN_DAMAGE = 0.0F;
    /**
     * Highest allowed {@link #boulderDamage}.
     */
    public static final float MAX_DAMAGE = 1000.0F;
    /**
     * Lowest allowed {@link #craterSize}: the explosion breaks no blocks.
     */
    public static final float MIN_CRATER_SIZE = 0.0F;
    /**
     * Highest allowed {@link #craterSize}: the crater of TNT; the boulder never breaks more.
     */
    public static final float MAX_CRATER_SIZE = 100.0F;

    /**
     * Health points of a catapult; 2 points are one heart in the HUD.
     */
    public float maxHealth = CatapultEntity.PROPERTIES.maxHealth();
    /**
     * Block-like hardness for breaking by holding the attack key (oak planks are 2).
     */
    public float breakHardness = CatapultEntity.PROPERTIES.breakHardness();
    /**
     * Length of the reload in seconds, rounded to whole ticks; the reload animation is played faster or slower to match.
     */
    public float reloadSeconds = CatapultEntity.PROPERTIES.reloadTicks() / 20.0F;
    /**
     * Whether the catapult starts reloading by itself whenever it is unloaded and a player operates it, after every
     * shot and when mounted; otherwise the gunner reloads with the reload key.
     */
    public boolean autoReload = false;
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
     * Launch speed of the boulder in the weakest throw, in blocks per tick; a target closer than this throw reaches is
     * overshot.
     */
    public float minBoulderSpeed = 1.0F;
    /**
     * Launch speed of the boulder in the strongest throw, in blocks per tick; a target farther than this throw reaches
     * is not reached. Never below {@link #minBoulderSpeed}.
     */
    public float maxBoulderSpeed = 3.0F;
    /**
     * Random spread of the boulder direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float boulderInaccuracy = 0.0F;
    /**
     * Damage of a direct hit by a boulder, in health points; the explosion that follows deals its own damage.
     */
    public float boulderDamage = 40.0F;
    /**
     * Size of the boulder's crater, in percent of the crater TNT leaves at the same spot (width and depth); the
     * explosion's damage to entities is TNT's regardless.
     */
    public float craterSize = 50.0F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public CatapultConfig() {
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default. The
     * strongest throw is raised to the weakest one if it was set lower.
     */
    @Override
    public void validate() {
        CatapultConfig defaults = new CatapultConfig();

        this.maxHealth = ModConfig.clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
        this.breakHardness = ModConfig.clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.reloadSeconds = ModConfig.clamp(this.reloadSeconds, defaults.reloadSeconds, MIN_RELOAD_SECONDS, MAX_RELOAD_SECONDS);
        this.minBoulderSpeed = ModConfig.clamp(this.minBoulderSpeed, defaults.minBoulderSpeed, MIN_BOULDER_SPEED, MAX_BOULDER_SPEED);
        this.maxBoulderSpeed = ModConfig.clamp(this.maxBoulderSpeed, defaults.maxBoulderSpeed, MIN_BOULDER_SPEED, MAX_BOULDER_SPEED);
        this.maxBoulderSpeed = Math.max(this.maxBoulderSpeed, this.minBoulderSpeed);
        this.boulderInaccuracy = ModConfig.clamp(this.boulderInaccuracy, defaults.boulderInaccuracy, MIN_BOULDER_INACCURACY, MAX_BOULDER_INACCURACY);
        this.boulderDamage = ModConfig.clamp(this.boulderDamage, defaults.boulderDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.craterSize = ModConfig.clamp(this.craterSize, defaults.craterSize, MIN_CRATER_SIZE, MAX_CRATER_SIZE);
        this.landingHealthKept = ModConfig.clamp(this.landingHealthKept, defaults.landingHealthKept, MIN_LANDING_HEALTH_KEPT, MAX_LANDING_HEALTH_KEPT);
    }
}
