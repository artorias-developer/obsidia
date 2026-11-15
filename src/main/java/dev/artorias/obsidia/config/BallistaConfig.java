package dev.artorias.obsidia.config;

import dev.artorias.obsidia.entity.siege.BallistaEntity;
import net.minecraft.util.Mth;

/**
 * Ballista section of {@link ObsidiaConfig}: durability, reload length and auto reload, projectile speed and spread, and damage. Field initializers
 * are the defaults, so values missing from the file keep them. Instances are never changed after they are applied,
 * see {@link ObsidiaConfig#apply}.
 */
public final class BallistaConfig {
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
    void validate() {
        BallistaConfig defaults = new BallistaConfig();

        this.maxHealth = clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
        this.breakHardness = clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.reloadSeconds = clamp(this.reloadSeconds, defaults.reloadSeconds, MIN_RELOAD_SECONDS, MAX_RELOAD_SECONDS);
        this.boltSpeed = clamp(this.boltSpeed, defaults.boltSpeed, MIN_BOLT_SPEED, MAX_BOLT_SPEED);
        this.boltInaccuracy = clamp(this.boltInaccuracy, defaults.boltInaccuracy, MIN_BOLT_INACCURACY, MAX_BOLT_INACCURACY);
        this.arrowDamage = clamp(this.arrowDamage, defaults.arrowDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.ballistaArrowDamage = clamp(this.ballistaArrowDamage, defaults.ballistaArrowDamage, MIN_DAMAGE, MAX_DAMAGE);
    }

    /**
     * Clamps a value into a range, replacing NaN and infinities with the default.
     *
     * @param value    value read from the file or the screen
     * @param fallback default used when the value is not a finite number
     * @param min      lowest allowed value
     * @param max      highest allowed value
     * @return the value in range
     */
    private static float clamp(float value, float fallback, float min, float max) {
        return Float.isFinite(value) ? Mth.clamp(value, min, max) : fallback;
    }
}
