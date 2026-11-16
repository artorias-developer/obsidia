package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.entity.siege.BallistaEntity;

/**
 * Ballista section of {@link SiegeConfig}: durability, reload length and auto reload, projectile speed and spread, and damage. Field initializers
 * are the defaults, so values missing from the file keep them. Instances are never changed after they are applied,
 * see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class BallistaConfig implements ModConfig {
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
     * Lowest allowed {@link #boltSpeed}; damage is divided by the speed, so it cannot be zero.
     */
    public static final float MIN_BOLT_SPEED = 0.5F;
    /**
     * Highest allowed {@link #boltSpeed}.
     */
    public static final float MAX_BOLT_SPEED = 20.0F;
    /**
     * Lowest allowed {@link #boltInaccuracy}.
     */
    public static final float MIN_BOLT_INACCURACY = 0.0F;
    /**
     * Highest allowed {@link #boltInaccuracy}.
     */
    public static final float MAX_BOLT_INACCURACY = 10.0F;
    /**
     * Lowest allowed damage.
     */
    public static final float MIN_DAMAGE = 0.0F;
    /**
     * Highest allowed damage.
     */
    public static final float MAX_DAMAGE = 1000.0F;

    /**
     * Health points of a ballista; 2 points are one heart in the HUD.
     */
    public float maxHealth = BallistaEntity.PROPERTIES.maxHealth();
    /**
     * Block-like hardness for breaking by holding the attack key (oak planks are 2).
     */
    public float breakHardness = BallistaEntity.PROPERTIES.breakHardness();
    /**
     * Length of the reload in seconds, rounded to whole ticks; the reload animation is played faster or slower to match.
     */
    public float reloadSeconds = BallistaEntity.PROPERTIES.reloadTicks() / 20.0F;
    /**
     * Whether the ballista starts reloading by itself whenever it is unloaded and a player operates it, after every shot
     * and when mounted; otherwise the gunner reloads with the reload key.
     */
    public boolean autoReload = false;
    /**
     * Launch speed of the projectile, in blocks per tick.
     */
    public float boltSpeed = 6.0F;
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
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        BallistaConfig defaults = new BallistaConfig();

        this.maxHealth = ModConfig.clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
        this.breakHardness = ModConfig.clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.reloadSeconds = ModConfig.clamp(this.reloadSeconds, defaults.reloadSeconds, MIN_RELOAD_SECONDS, MAX_RELOAD_SECONDS);
        this.boltSpeed = ModConfig.clamp(this.boltSpeed, defaults.boltSpeed, MIN_BOLT_SPEED, MAX_BOLT_SPEED);
        this.boltInaccuracy = ModConfig.clamp(this.boltInaccuracy, defaults.boltInaccuracy, MIN_BOLT_INACCURACY, MAX_BOLT_INACCURACY);
        this.arrowDamage = ModConfig.clamp(this.arrowDamage, defaults.arrowDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.ballistaArrowDamage = ModConfig.clamp(this.ballistaArrowDamage, defaults.ballistaArrowDamage, MIN_DAMAGE, MAX_DAMAGE);
    }
}
