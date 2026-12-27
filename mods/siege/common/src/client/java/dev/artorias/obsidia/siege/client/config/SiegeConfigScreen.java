package dev.artorias.obsidia.siege.client.config;

import dev.artorias.obsidia.core.client.config.ConfigMenuScreen;
import dev.artorias.obsidia.core.client.config.ConfigScreen;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.client.ObsidiaSiegeClient;
import dev.artorias.obsidia.siege.config.base.ArmedWeaponConfig;
import dev.artorias.obsidia.siege.config.BallistaConfig;
import dev.artorias.obsidia.siege.config.CannonConfig;
import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.CloudLadderConfig;
import dev.artorias.obsidia.siege.config.BatteringRamConfig;
import dev.artorias.obsidia.siege.config.RepairHammerConfig;
import dev.artorias.obsidia.siege.config.base.RollingConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.config.base.SiegeWeaponConfig;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * Settings screen of Obsidia Siege, opened from Mod Menu: one section per weapon and one for the repair hammer on top of the core
 * {@link ConfigScreen}.
 */
public class SiegeConfigScreen extends ConfigScreen<SiegeConfig> {
    /**
     * Creates the first settings screen of the mod, from which this one and the client settings open.
     *
     * @param parent screen to return to when it is closed
     * @return the screen
     */
    public static Screen createMenu(@Nullable Screen parent) {
        return new ConfigMenuScreen(parent, ObsidiaSiege.MOD_ID, ObsidiaSiegeClient.CONFIG, SiegeConfigScreen::new);
    }

    /**
     * Creates the screen.
     *
     * @param parent screen to return to when this one is closed
     */
    public SiegeConfigScreen(@Nullable Screen parent) {
        super(parent, ObsidiaSiege.MOD_ID, SiegeConfig.FILE);
    }

    /**
     * Adds the ballista section, then the cannon section, then the multi-barrel cannon section, then the catapult section, then the ram section, then the
     * mantlet section (only the general subsection), then the cloud ladder section (only the general subsection, with
     * the speed of the length change after the rolling speed), then the repair hammer section, whose rows are under the general subsection. Every weapon section starts with the general subsection (the common rows, the rolling
     * speed of a weapon on wheels, then the weapon's own general settings such as spread), followed by a subsection per
     * projectile or per kind of action with its settings.
     */
    @Override
    protected void addSettings() {
        addWeaponSection("ballista", config -> config.ballista);
        addReload("ballista", config -> config.ballista);
        addNumber("ballista.bolt_inaccuracy", config -> config.ballista.boltInaccuracy, (config, value) -> config.ballista.boltInaccuracy = value,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addSubsection("ballista.arrow");
        addNumber("ballista.arrow_damage", config -> config.ballista.arrowDamage, (config, value) -> config.ballista.arrowDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addSubsection("ballista.ballista_arrow");
        addNumber("ballista.ballista_arrow_damage", config -> config.ballista.ballistaArrowDamage, (config, value) -> config.ballista.ballistaArrowDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addSubsection("ballista.bola");
        addNumber("ballista.bola_damage", config -> config.ballista.bolaDamage, (config, value) -> config.ballista.bolaDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addNumber("ballista.entangle_slowdown", config -> config.ballista.entangleSlowdown, (config, value) -> config.ballista.entangleSlowdown = value,
                BallistaConfig.MIN_ENTANGLE_SLOWDOWN, BallistaConfig.MAX_ENTANGLE_SLOWDOWN);
        addInteger("ballista.entangle_seconds", config -> config.ballista.entangleSeconds, (config, value) -> config.ballista.entangleSeconds = value,
                BallistaConfig.MIN_ENTANGLE_SECONDS, BallistaConfig.MAX_ENTANGLE_SECONDS);
        addWeaponSection("cannon", config -> config.cannon);
        addReload("cannon", config -> config.cannon);
        addRollSpeed("cannon", config -> config.cannon);
        addNumber("cannon.recoil_distance", config -> config.cannon.recoilDistance, (config, value) -> config.cannon.recoilDistance = value,
                CannonConfig.MIN_RECOIL_DISTANCE, CannonConfig.MAX_RECOIL_DISTANCE);
        addNumber("cannon.ball_inaccuracy", config -> config.cannon.ballInaccuracy, (config, value) -> config.cannon.ballInaccuracy = value,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addSubsection("cannon.ball");
        addNumber("cannon.ball_damage", config -> config.cannon.ballDamage, (config, value) -> config.cannon.ballDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addInteger("cannon.crater_blocks", config -> config.cannon.craterBlocks, (config, value) -> config.cannon.craterBlocks = value,
                SiegeWeaponConfig.MIN_CRATER_BLOCKS, SiegeWeaponConfig.MAX_CRATER_BLOCKS);
        addSubsection("cannon.smoke_shell");
        addNumber("cannon.smoke_shell_damage", config -> config.cannon.smokeShellDamage, (config, value) -> config.cannon.smokeShellDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addInteger("cannon.smoke_radius", config -> config.cannon.smokeRadius, (config, value) -> config.cannon.smokeRadius = value,
                CannonConfig.MIN_SMOKE_RADIUS, CannonConfig.MAX_SMOKE_RADIUS);
        addInteger("cannon.smoke_seconds", config -> config.cannon.smokeSeconds, (config, value) -> config.cannon.smokeSeconds = value,
                CannonConfig.MIN_SMOKE_SECONDS, CannonConfig.MAX_SMOKE_SECONDS);
        addSubsection("cannon.grapeshot");
        addNumber("cannon.grapeshot_damage", config -> config.cannon.grapeshotDamage, (config, value) -> config.cannon.grapeshotDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addNumber("cannon.grapeshot_inaccuracy", config -> config.cannon.grapeshotInaccuracy, (config, value) -> config.cannon.grapeshotInaccuracy = value,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addWeaponSection("multi_barrel_cannon", config -> config.multiBarrelCannon);
        addReload("multi_barrel_cannon", config -> config.multiBarrelCannon);
        addRollSpeed("multi_barrel_cannon", config -> config.multiBarrelCannon);
        addNumber("multi_barrel_cannon.recoil_distance", config -> config.multiBarrelCannon.recoilDistance,
                (config, value) -> config.multiBarrelCannon.recoilDistance = value, CannonConfig.MIN_RECOIL_DISTANCE, CannonConfig.MAX_RECOIL_DISTANCE);
        addNumber("multi_barrel_cannon.ball_inaccuracy", config -> config.multiBarrelCannon.ballInaccuracy,
                (config, value) -> config.multiBarrelCannon.ballInaccuracy = value, SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addSubsection("multi_barrel_cannon.ball");
        addNumber("multi_barrel_cannon.ball_damage", config -> config.multiBarrelCannon.ballDamage,
                (config, value) -> config.multiBarrelCannon.ballDamage = value, SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addWeaponSection("catapult", config -> config.catapult);
        addReload("catapult", config -> config.catapult);
        addRollSpeed("catapult", config -> config.catapult);
        addNumber("catapult.boulder_inaccuracy", config -> config.catapult.boulderInaccuracy, (config, value) -> config.catapult.boulderInaccuracy = value,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addSubsection("catapult.passenger");
        addToggle("catapult.cup_seat", config -> config.catapult.cupSeat, (config, value) -> config.catapult.cupSeat = value);
        addNumber("catapult.landing_health_kept", config -> config.catapult.landingHealthKept, (config, value) -> config.catapult.landingHealthKept = value,
                CatapultConfig.MIN_LANDING_HEALTH_KEPT, CatapultConfig.MAX_LANDING_HEALTH_KEPT);
        addSubsection("catapult.boulder");
        addNumber("catapult.boulder_damage", config -> config.catapult.boulderDamage, (config, value) -> config.catapult.boulderDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addInteger("catapult.boulder_crater_blocks", config -> config.catapult.craterBlocks, (config, value) -> config.catapult.craterBlocks = value,
                SiegeWeaponConfig.MIN_CRATER_BLOCKS, SiegeWeaponConfig.MAX_CRATER_BLOCKS);
        addSubsection("catapult.stone_bundle");
        addNumber("catapult.fragment_damage", config -> config.catapult.fragmentDamage, (config, value) -> config.catapult.fragmentDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addNumber("catapult.fragment_radius", config -> config.catapult.fragmentRadius, (config, value) -> config.catapult.fragmentRadius = value,
                CatapultConfig.MIN_FRAGMENT_RADIUS, CatapultConfig.MAX_FRAGMENT_RADIUS);
        addSubsection("catapult.fire_pot");
        addNumber("catapult.fire_pot_damage", config -> config.catapult.firePotDamage, (config, value) -> config.catapult.firePotDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addInteger("catapult.fire_radius", config -> config.catapult.fireRadius, (config, value) -> config.catapult.fireRadius = value,
                CatapultConfig.MIN_FIRE_RADIUS, CatapultConfig.MAX_FIRE_RADIUS);
        addSubsection("catapult.beehive");
        addNumber("catapult.beehive_damage", config -> config.catapult.beehiveDamage, (config, value) -> config.catapult.beehiveDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addInteger("catapult.bee_count", config -> config.catapult.beeCount, (config, value) -> config.catapult.beeCount = value,
                CatapultConfig.MIN_BEE_COUNT, CatapultConfig.MAX_BEE_COUNT);
        addInteger("catapult.bee_lifetime_seconds", config -> config.catapult.beeLifetimeSeconds,
                (config, value) -> config.catapult.beeLifetimeSeconds = value, CatapultConfig.MIN_BEE_LIFETIME_SECONDS,
                CatapultConfig.MAX_BEE_LIFETIME_SECONDS);
        addWeaponSection("battering_ram", config -> config.batteringRam);
        addReload("battering_ram", config -> config.batteringRam);
        addRollSpeed("battering_ram", config -> config.batteringRam);
        addSubsection("battering_ram.strike");
        addInteger("battering_ram.hits_to_break", config -> config.batteringRam.hitsToBreak, (config, value) -> config.batteringRam.hitsToBreak = value,
                BatteringRamConfig.MIN_HITS_TO_BREAK, BatteringRamConfig.MAX_HITS_TO_BREAK);
        addNumber("battering_ram.strike_damage", config -> config.batteringRam.strikeDamage, (config, value) -> config.batteringRam.strikeDamage = value,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addWeaponSection("mantlet", config -> config.mantlet);
        addRollSpeed("mantlet", config -> config.mantlet);
        addWeaponSection("cloud_ladder", config -> config.cloudLadder);
        addRollSpeed("cloud_ladder", config -> config.cloudLadder);
        addNumber("cloud_ladder.length_change_speed", config -> config.cloudLadder.lengthChangeSpeed,
                (config, value) -> config.cloudLadder.lengthChangeSpeed = value, CloudLadderConfig.MIN_LENGTH_CHANGE_SPEED,
                CloudLadderConfig.MAX_LENGTH_CHANGE_SPEED);
        addSection("repair_hammer");
        addSubsection("general");
        addNumber("repair_hammer.health_per_use", config -> config.repairHammer.healthPerUse, (config, value) -> config.repairHammer.healthPerUse = value,
                RepairHammerConfig.MIN_HEALTH_PER_USE, RepairHammerConfig.MAX_HEALTH_PER_USE);
        addNumber("repair_hammer.cooldown_seconds", config -> config.repairHammer.cooldownSeconds,
                (config, value) -> config.repairHammer.cooldownSeconds = value, RepairHammerConfig.MIN_COOLDOWN_SECONDS,
                RepairHammerConfig.MAX_COOLDOWN_SECONDS);
    }

    /**
     * Adds the header of a weapon section, the general subsection ({@code general}, shared by every weapon) and the rows
     * every weapon has: maximum health, whether it can be broken and break hardness while empty and while ridden, see {@link SiegeWeaponConfig}. The keys are
     * {@code <name>.<setting>}.
     *
     * @param name    name of the weapon, the section key and the prefix of its setting keys
     * @param section reads the weapon's section from the edited settings
     */
    private void addWeaponSection(String name, Function<SiegeConfig, SiegeWeaponConfig> section) {
        addSection(name);
        addSubsection("general");
        addNumber(name + ".max_health", config -> section.apply(config).maxHealth, (config, value) -> section.apply(config).maxHealth = value,
                SiegeWeaponConfig.MIN_MAX_HEALTH, SiegeWeaponConfig.MAX_MAX_HEALTH);
        addToggle(name + ".breakable", config -> section.apply(config).breakable, (config, value) -> section.apply(config).breakable = value);
        addNumber(name + ".break_hardness", config -> section.apply(config).breakHardness, (config, value) -> section.apply(config).breakHardness = value,
                SiegeWeaponConfig.MIN_BREAK_HARDNESS, SiegeWeaponConfig.MAX_BREAK_HARDNESS);
        addNumber(name + ".occupied_break_hardness", config -> section.apply(config).occupiedBreakHardness,
                (config, value) -> section.apply(config).occupiedBreakHardness = value, SiegeWeaponConfig.MIN_BREAK_HARDNESS,
                SiegeWeaponConfig.MAX_BREAK_HARDNESS);
    }

    /**
     * Adds the reload length and auto reload rows of an armed weapon, see {@link ArmedWeaponConfig}. The keys are
     * {@code <name>.reload_seconds} and {@code <name>.auto_reload}.
     *
     * @param name    name of the weapon, the prefix of its setting keys
     * @param section reads the weapon's section from the edited settings
     */
    private void addReload(String name, Function<SiegeConfig, ArmedWeaponConfig> section) {
        addNumber(name + ".reload_seconds", config -> section.apply(config).reloadSeconds, (config, value) -> section.apply(config).reloadSeconds = value,
                ArmedWeaponConfig.MIN_RELOAD_SECONDS, ArmedWeaponConfig.MAX_RELOAD_SECONDS);
        addToggle(name + ".auto_reload", config -> section.apply(config).autoReload, (config, value) -> section.apply(config).autoReload = value);
    }

    /**
     * Adds the rolling speed row of a weapon on wheels, see {@link RollingConfig}. The key is {@code <name>.roll_speed}.
     *
     * @param name    name of the weapon, the prefix of its setting keys
     * @param section reads the weapon's section from the edited settings
     */
    private void addRollSpeed(String name, Function<SiegeConfig, RollingConfig> section) {
        addNumber(name + ".roll_speed", config -> section.apply(config).getRollSpeed(), (config, value) -> section.apply(config).setRollSpeed(value),
                RollingConfig.MIN_ROLL_SPEED, RollingConfig.MAX_ROLL_SPEED);
    }
}
