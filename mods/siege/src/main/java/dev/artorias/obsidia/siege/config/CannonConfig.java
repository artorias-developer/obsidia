package dev.artorias.obsidia.siege.config;

import dev.artorias.obsidia.core.config.ModConfig;
import dev.artorias.obsidia.siege.config.base.RollingWeaponConfig;
import dev.artorias.obsidia.siege.entity.siege.CannonEntity;

/**
 * Cannon section of {@link SiegeConfig}: the common settings of a weapon on wheels ({@link RollingWeaponConfig}), ball
 * spread, damage, crater size, recoil, smoke shell damage, the radius and duration of its cloud, and grapeshot spread and pellet damage. Field initializers are the defaults, so values missing from the file keep them. Instances
 * are never changed after they are applied, see {@link dev.artorias.obsidia.core.config.ConfigFile#apply}.
 */
public final class CannonConfig extends RollingWeaponConfig {
    /**
     * Lowest allowed {@link #recoilDistance}: the cannon stays in place when it fires.
     */
    public static final float MIN_RECOIL_DISTANCE = 0.0F;
    /**
     * Highest allowed {@link #recoilDistance}.
     */
    public static final float MAX_RECOIL_DISTANCE = 2.0F;
    /**
     * Smallest allowed {@link #smokeRadius}, in blocks.
     */
    public static final int MIN_SMOKE_RADIUS = 1;
    /**
     * Largest allowed {@link #smokeRadius}, in blocks.
     */
    public static final int MAX_SMOKE_RADIUS = 8;
    /**
     * Shortest allowed {@link #smokeSeconds}.
     */
    public static final int MIN_SMOKE_SECONDS = 1;
    /**
     * Longest allowed {@link #smokeSeconds}.
     */
    public static final int MAX_SMOKE_SECONDS = 60;

    /**
     * Random spread of the ball direction, same scale as vanilla bows (a fully drawn bow has 1).
     */
    public float ballInaccuracy = 0.0F;
    /**
     * Damage of a direct hit by a cannon ball, in health points; the explosion that
     * follows deals its own damage.
     */
    public float ballDamage = 30.0F;
    /**
     * Number of blocks the cannon ball's explosion breaks: the ones closest to its centre among those TNT would break at
     * the same spot, never more than TNT; the explosion's damage to entities is TNT's regardless.
     */
    public int craterBlocks = 12;
    /**
     * How far every shot pushes the cannon back, in blocks.
     */
    public float recoilDistance = (float) CannonEntity.PROPERTIES.recoilDistance();
    /**
     * Radius of the cloud of blinding smoke a smoke shell leaves where it hits, in blocks.
     */
    public int smokeRadius = 5;
    /**
     * How long the cloud of a smoke shell lasts, in seconds.
     */
    public int smokeSeconds = 30;
    /**
     * Damage of a direct hit by a smoke shell, in health points.
     */
    public float smokeShellDamage = 10.0F;
    /**
     * Random spread of every grapeshot pellet, same scale as {@link #ballInaccuracy}.
     */
    public float grapeshotInaccuracy = 6.0F;
    /**
     * Damage of one grapeshot pellet, in health points.
     */
    public float grapeshotDamage = 4.0F;

    /**
     * Creates the section with default values. Also used by Gson when reading the file.
     */
    public CannonConfig() {
        super(CannonEntity.PROPERTIES);
    }

    /**
     * Brings every value into its allowed range; values that are not finite numbers fall back to the default.
     */
    @Override
    public void validate() {
        CannonConfig defaults = new CannonConfig();

        validateCommon(defaults);
        this.ballInaccuracy = ModConfig.clamp(this.ballInaccuracy, defaults.ballInaccuracy, MIN_INACCURACY, MAX_INACCURACY);
        this.ballDamage = ModConfig.clamp(this.ballDamage, defaults.ballDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.craterBlocks = ModConfig.clamp(this.craterBlocks, MIN_CRATER_BLOCKS, MAX_CRATER_BLOCKS);
        this.recoilDistance = ModConfig.clamp(this.recoilDistance, defaults.recoilDistance, MIN_RECOIL_DISTANCE, MAX_RECOIL_DISTANCE);
        this.smokeShellDamage = ModConfig.clamp(this.smokeShellDamage, defaults.smokeShellDamage, MIN_DAMAGE, MAX_DAMAGE);
        this.smokeRadius = ModConfig.clamp(this.smokeRadius, MIN_SMOKE_RADIUS, MAX_SMOKE_RADIUS);
        this.smokeSeconds = ModConfig.clamp(this.smokeSeconds, MIN_SMOKE_SECONDS, MAX_SMOKE_SECONDS);
        this.grapeshotInaccuracy = ModConfig.clamp(this.grapeshotInaccuracy, defaults.grapeshotInaccuracy, MIN_INACCURACY, MAX_INACCURACY);
        this.grapeshotDamage = ModConfig.clamp(this.grapeshotDamage, defaults.grapeshotDamage, MIN_DAMAGE, MAX_DAMAGE);
    }
}
