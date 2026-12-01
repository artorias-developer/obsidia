package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.base.RollingWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.BatteringRamEntity;

/**
 * Battering ram section of {@link SiegeConfig}: the common settings of a weapon on wheels ({@link RollingWeaponConfig}),
 * how many strikes break a block and the damage of a strike to mobs and players. Field initializers are the defaults,
 * so values missing from the file keep them. Instances are never changed after they are applied, see
 * {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class BatteringRamConfig extends RollingWeaponConfig {
    /**
     * Lowest allowed {@link #hitsToBreak}: every strike breaks the blocks it hits.
     */
    public static final int MIN_HITS_TO_BREAK = 1;
    /**
     * Highest allowed {@link #hitsToBreak}.
     */
    public static final int MAX_HITS_TO_BREAK = 10;

    /**
     * Number of strikes that break a block; the blocks crack more with every strike before it.
     */
    public int hitsToBreak = 3;
    /**
     * Damage a strike deals to every mob and player the beam's head hits, in health points.
     */
    public float strikeDamage = 20.0F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public BatteringRamConfig() {
        super(BatteringRamEntity.PROPERTIES);
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        BatteringRamConfig defaults = new BatteringRamConfig();

        validateCommon(defaults);
        this.hitsToBreak = ModConfig.clamp(this.hitsToBreak, MIN_HITS_TO_BREAK, MAX_HITS_TO_BREAK);
        this.strikeDamage = ModConfig.clamp(this.strikeDamage, defaults.strikeDamage, MIN_DAMAGE, MAX_DAMAGE);
    }
}
