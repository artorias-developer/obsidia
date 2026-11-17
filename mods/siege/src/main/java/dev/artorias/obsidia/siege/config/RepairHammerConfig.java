package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.item.RepairHammerItem;

/**
 * Repair hammer section of {@link SiegeConfig}: how much health one use of the hammer gives back to a siege weapon and
 * how many uses the hammer has (its durability, one point per use). Field initializers are the defaults, so
 * values missing from the file keep them. Instances are never changed after they are applied, see
 * {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class RepairHammerConfig implements ModConfig {
    /**
     * Lowest allowed {@link #healthPerUse}.
     */
    public static final float MIN_HEALTH_PER_USE = 1.0F;
    /**
     * Highest allowed {@link #healthPerUse}.
     */
    public static final float MAX_HEALTH_PER_USE = 1000.0F;
    /**
     * Lowest allowed {@link #uses}.
     */
    public static final float MIN_USES = 1.0F;
    /**
     * Highest allowed {@link #uses}.
     */
    public static final float MAX_USES = 10000.0F;

    /**
     * Health points one use of the hammer restores at most; 2 points are one heart in the HUD.
     */
    public float healthPerUse = 10.0F;
    /**
     * Number of uses of the hammer, its durability shown by the durability bar. A whole number; hammers in players'
     * inventories take a changed value over, see {@link RepairHammerItem#applyConfiguredDurability}.
     */
    public float uses = RepairHammerItem.DEFAULT_USES;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public RepairHammerConfig() {
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default. The
     * number of uses is rounded to a whole number.
     */
    @Override
    public void validate() {
        RepairHammerConfig defaults = new RepairHammerConfig();

        this.healthPerUse = ModConfig.clamp(this.healthPerUse, defaults.healthPerUse, MIN_HEALTH_PER_USE, MAX_HEALTH_PER_USE);
        this.uses = Math.round(ModConfig.clamp(this.uses, defaults.uses, MIN_USES, MAX_USES));
    }
}
