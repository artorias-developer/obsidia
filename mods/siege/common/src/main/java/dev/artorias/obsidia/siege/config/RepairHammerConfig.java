package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.item.RepairHammerItem;
import net.minecraft.SharedConstants;

/**
 * Repair hammer section of {@link SiegeConfig}: how much health one use of the hammer gives back to a siege weapon
 * and how long the hammer waits before the next use; the number of uses is fixed, see {@link RepairHammerItem#USES}. Field initializers are the defaults, so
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
    public static final float MAX_HEALTH_PER_USE = 5000.0F;
    /**
     * Shortest allowed {@link #cooldownSeconds}, one tick.
     */
    public static final float MIN_COOLDOWN_SECONDS = 0.05F;
    /**
     * Longest allowed {@link #cooldownSeconds}.
     */
    public static final float MAX_COOLDOWN_SECONDS = 10.0F;

    /**
     * Health points one use of the hammer restores at most; 2 points are one heart in the HUD.
     */
    public float healthPerUse = 15.0F;
    /**
     * Time after a use before the hammer can repair again, in seconds.
     */
    public float cooldownSeconds = 1.0F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public RepairHammerConfig() {
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        RepairHammerConfig defaults = new RepairHammerConfig();

        this.healthPerUse = ModConfig.clamp(this.healthPerUse, defaults.healthPerUse, MIN_HEALTH_PER_USE, MAX_HEALTH_PER_USE);
        this.cooldownSeconds = ModConfig.clamp(this.cooldownSeconds, defaults.cooldownSeconds, MIN_COOLDOWN_SECONDS, MAX_COOLDOWN_SECONDS);
    }

    /**
     * Returns the cooldown after a use in ticks.
     *
     * @return {@link #cooldownSeconds} in whole ticks, at least 1
     */
    public int getCooldownTicks() {
        return Math.max(1, Math.round(this.cooldownSeconds * SharedConstants.TICKS_PER_SECOND));
    }
}
