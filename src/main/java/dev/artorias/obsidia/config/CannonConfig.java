package dev.artorias.obsidia.config;

import dev.artorias.obsidia.entity.siege.CannonEntity;
import net.minecraft.util.Mth;

/**
 * Cannon section of {@link ObsidiaConfig}: durability, reload length and auto reload, ball speed and spread, damage, crater size and recoil. Field initializers are the
 * defaults, so values missing from the file keep them. Instances are never changed after they are applied, see
 * {@link ObsidiaConfig#apply}.
 */
public final class CannonConfig {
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
     * Lowest allowed {@link #ballSpeed}; damage is divided by the speed, so it cannot be zero.
     */
    public static final float MIN_BALL_SPEED = 0.5F;
    /**
     * Highest allowed {@link #ballSpeed}.
     */
    public static final float MAX_BALL_SPEED = 20.0F;
    /**
     * Lowest allowed {@link #ballInaccuracy}.
     */
    public static final float MIN_BALL_INACCURACY = 0.0F;
    /**
     * Highest allowed {@link #ballInaccuracy}.
     */
    public static final float MAX_BALL_INACCURACY = 10.0F;
    /**
     * Lowest allowed {@link #ballDamage}.
     */
    public static final float MIN_DAMAGE = 0.0F;
    /**
     * Highest allowed {@link #ballDamage}.
     */
    public static final float MAX_DAMAGE = 1000.0F;
    /**
     * Lowest allowed {@link #craterSize}: the explosion breaks no blocks.
     */
    public static final float MIN_CRATER_SIZE = 0.0F;
    /**
     * Highest allowed {@link #craterSize}: the crater of TNT; the ball never breaks more.
     */
    public static final float MAX_CRATER_SIZE = 100.0F;
    /**
     * Lowest allowed {@link #recoilDistance}: the cannon stays in place when it fires.
     */
    public static final float MIN_RECOIL_DISTANCE = 0.0F;
    /**
     * Highest allowed {@link #recoilDistance}.
     */
    public static final float MAX_RECOIL_DISTANCE = 2.0F;

    /**
     * Health points of a cannon; 2 points are one heart in the HUD.
     */
    public float maxHealth = CannonEntity.PROPERTIES.maxHealth();
    /**
     * Block-like hardness for breaking by holding the attack key (oak planks are 2).
     */
    public float breakHardness = CannonEntity.PROPERTIES.breakHardness();
    /**
     * Length of the reload in seconds, rounded to whole ticks; the reload animation is played faster or slower to match.
     */
    public float reloadSeconds = CannonEntity.PROPERTIES.reloadTicks() / 20.0F;
    /**
     * Whether the cannon starts reloading by itself whenever it is unloaded and a player operates it, after every shot
     * and when mounted; otherwise the gunner reloads with the reload key.
     */
    public boolean autoReload = false;
    /**
     * Launch speed of the cannon ball, in blocks per tick.
     */
    public float ballSpeed = 4.0F;
    /**
     * Random spread of the ball direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float ballInaccuracy = 0.0F;
    /**
     * Damage of a direct hit by a cannon ball, in health points; the explosion that
     * follows deals its own damage.
     */
    public float ballDamage = 48.0F;
    /**
     * Size of the cannon ball's crater, in percent of the crater TNT leaves at the same spot (width and depth); the
     * explosion's damage to entities is TNT's regardless.
     */
    public float craterSize = 50.0F;
    /**
     * How far every shot pushes the cannon back, in blocks.
     */
    public float recoilDistance = (float) CannonEntity.PROPERTIES.recoilDistance();

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public CannonConfig() {
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    void validate() {
        CannonConfig defaults = new CannonConfig();

        this.maxHealth = clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
        this.breakHardness = clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.reloadSeconds = clamp(this.reloadSeconds, defaults.reloadSeconds, MIN_RELOAD_SECONDS, MAX_RELOAD_SECONDS);
        this.ballSpeed = clamp(this.ballSpeed, defaults.ballSpeed, MIN_BALL_SPEED, MAX_BALL_SPEED);
        this.ballInaccuracy = clamp(this.ballInaccuracy, defaults.ballInaccuracy, MIN_BALL_INACCURACY, MAX_BALL_INACCURACY);
        this.ballDamage = clamp(this.ballDamage, defaults.ballDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.craterSize = clamp(this.craterSize, defaults.craterSize, MIN_CRATER_SIZE, MAX_CRATER_SIZE);
        this.recoilDistance = clamp(this.recoilDistance, defaults.recoilDistance, MIN_RECOIL_DISTANCE, MAX_RECOIL_DISTANCE);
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
