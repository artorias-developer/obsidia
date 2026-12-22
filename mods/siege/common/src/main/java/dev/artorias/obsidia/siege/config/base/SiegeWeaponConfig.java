package dev.artorias.obsidia.siege.config.base;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponProperties;

/**
 * Settings every siege weapon section of {@link SiegeConfig} has, armed or not: durability and breaking by hand. Armed
 * weapons extend {@link ArmedWeaponConfig} (reload), weapons on wheels implement {@link RollingConfig} (rolling speed).
 * A weapon section extends it with its own settings and validates them after {@link #validateCommon}; the
 * weapon reads these through {@code SiegeWeaponEntity.getConfig()}. Field initializers are the defaults, taken from the
 * weapon's {@link SiegeWeaponProperties}, so values missing from the file keep them. Instances are never changed after
 * they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public abstract class SiegeWeaponConfig implements ModConfig {
    /**
     * Lowest allowed {@link #maxHealth}.
     */
    public static final float MIN_MAX_HEALTH = 1.0F;
    /**
     * Highest allowed {@link #maxHealth}.
     */
    public static final float MAX_MAX_HEALTH = 5000.0F;
    /**
     * Lowest allowed {@link #breakHardness}, that of the weakest vanilla blocks such as torches: broken at once.
     */
    public static final float MIN_BREAK_HARDNESS = 0.0F;
    /**
     * Highest allowed {@link #breakHardness}, that of the hardest breakable vanilla block, reinforced deepslate.
     */
    public static final float MAX_BREAK_HARDNESS = 55.0F;
    /**
     * Default {@link #occupiedBreakHardness} of every weapon, a minute by bare hand.
     */
    public static final float DEFAULT_OCCUPIED_BREAK_HARDNESS = 40.0F;
    /**
     * Lowest allowed projectile spread.
     */
    public static final float MIN_INACCURACY = 0.0F;
    /**
     * Highest allowed projectile spread.
     */
    public static final float MAX_INACCURACY = 10.0F;
    /**
     * Lowest allowed damage.
     */
    public static final float MIN_DAMAGE = 0.0F;
    /**
     * Highest allowed damage.
     */
    public static final float MAX_DAMAGE = 5000.0F;
    /**
     * Lowest allowed number of blocks the explosion of a projectile breaks.
     */
    public static final int MIN_CRATER_BLOCKS = 1;
    /**
     * Highest allowed number of blocks the explosion of a projectile breaks; the projectile never breaks more than TNT
     * would at the same spot.
     */
    public static final int MAX_CRATER_BLOCKS = 50;

    /**
     * Health points of the weapon; 2 points are one heart in the HUD.
     */
    public float maxHealth;
    /**
     * Whether players can break the weapon by holding the attack key; creative players always can. Damage still
     * destroys it.
     */
    public boolean breakable = true;
    /**
     * Block-like hardness for breaking by holding the attack key while nobody rides the weapon (oak planks are 2).
     */
    public float breakHardness;
    /**
     * Block-like hardness for breaking by holding the attack key while anyone rides the weapon.
     */
    public float occupiedBreakHardness = DEFAULT_OCCUPIED_BREAK_HARDNESS;

    /**
     * Creates the common settings with the defaults of a weapon.
     *
     * @param properties tuning of the weapon, whose health and break hardness are the defaults
     */
    protected SiegeWeaponConfig(SiegeWeaponProperties properties) {
        this.maxHealth = properties.maxHealth();
        this.breakHardness = properties.breakHardness();
    }

    /**
     * Brings the common values into their allowed range; values that are not finite numbers fall back to the default.
     * Called first by every section's {@link #validate()}.
     *
     * @param defaults a section of the same weapon with default values
     */
    protected void validateCommon(SiegeWeaponConfig defaults) {
        this.maxHealth = ModConfig.clamp(this.maxHealth, defaults.maxHealth, MIN_MAX_HEALTH, MAX_MAX_HEALTH);
        this.breakHardness = ModConfig.clamp(this.breakHardness, defaults.breakHardness, MIN_BREAK_HARDNESS, MAX_BREAK_HARDNESS);
        this.occupiedBreakHardness = ModConfig.clamp(this.occupiedBreakHardness, defaults.occupiedBreakHardness, MIN_BREAK_HARDNESS,
                MAX_BREAK_HARDNESS);
    }
}
