package dev.artorias.obsidia.config;

import dev.artorias.obsidia.entity.siege.BallistaEntity;
import net.minecraft.util.Mth;

/**
 * Ballista section of {@link ObsidiaConfig}: durability, projectile speed and spread, and damage. Field initializers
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
	 * Lowest allowed damage multiplier.
	 */
	public static final float MIN_DAMAGE_MULTIPLIER = 0.0F;
	/**
	 * Highest allowed damage multiplier.
	 */
	public static final float MAX_DAMAGE_MULTIPLIER = 100.0F;

	/**
	 * Health points of a ballista; 2 points are one heart in the HUD.
	 */
	public float maxHealth = BallistaEntity.PROPERTIES.maxHealth();
	/**
	 * Block-like hardness for breaking by holding the attack key (oak planks are 2).
	 */
	public float breakHardness = BallistaEntity.PROPERTIES.breakHardness();
	/**
	 * Launch speed of the projectile, in blocks per tick.
	 */
	public float boltSpeed = 6.0F;
	/**
	 * Random spread of the projectile direction, same scale as vanilla bows (a fully drawn bow has 1).
	 */
	public float boltInaccuracy = 0.0F;
	/**
	 * Damage of a vanilla arrow fired by the ballista, relative to {@link BallistaEntity#BOW_ARROW_DAMAGE}.
	 */
	public float arrowDamageMultiplier = 3.0F;
	/**
	 * Damage of a ballista arrow, relative to {@link BallistaEntity#BOW_ARROW_DAMAGE}.
	 */
	public float ballistaArrowDamageMultiplier = 6.0F;

	/**
	 * Creates the section with default values. Also used by Gson when reading the file.
	 */
	public BallistaConfig() {}

	/**
	 * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
	 */
	void validate() {
		BallistaConfig defaults = new BallistaConfig();

		this.maxHealth = clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
		this.breakHardness = clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
		this.boltSpeed = clamp(this.boltSpeed, defaults.boltSpeed, MIN_BOLT_SPEED, MAX_BOLT_SPEED);
		this.boltInaccuracy = clamp(this.boltInaccuracy, defaults.boltInaccuracy, MIN_BOLT_INACCURACY, MAX_BOLT_INACCURACY);
		this.arrowDamageMultiplier = clamp(this.arrowDamageMultiplier, defaults.arrowDamageMultiplier,
				MIN_DAMAGE_MULTIPLIER, MAX_DAMAGE_MULTIPLIER);
		this.ballistaArrowDamageMultiplier = clamp(this.ballistaArrowDamageMultiplier, defaults.ballistaArrowDamageMultiplier,
				MIN_DAMAGE_MULTIPLIER, MAX_DAMAGE_MULTIPLIER);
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
