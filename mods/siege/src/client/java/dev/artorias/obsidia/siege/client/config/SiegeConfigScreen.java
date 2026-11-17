package dev.artorias.obsidia.siege.client.config;

import dev.artorias.obsidia.core.client.config.ConfigScreen;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.config.CannonConfig;
import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.RepairHammerConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.config.SiegeWeaponConfig;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

import java.util.function.Function;

/**
 * Settings screen of Obsidia Siege, opened from Mod Menu: one section per weapon and one for the repair hammer on top of the core
 * {@link ConfigScreen}.
 */
public class SiegeConfigScreen extends ConfigScreen<SiegeConfig> {
    /**
     * Creates the screen.
     *
     * @param parent screen to return to when this one is closed
     */
    public SiegeConfigScreen(@Nullable Screen parent) {
        super(parent, ObsidiaSiege.MOD_ID, SiegeConfig.FILE);
    }

    /**
     * Adds the ballista section, then the cannon section, then the catapult section, then the repair hammer section.
     */
    @Override
    protected void addSettings() {
        addWeaponSection("ballista", c -> c.ballista);
        addNumber("ballista.bolt_inaccuracy", c -> c.ballista.boltInaccuracy, (c, v) -> c.ballista.boltInaccuracy = v,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addNumber("ballista.arrow_damage", c -> c.ballista.arrowDamage, (c, v) -> c.ballista.arrowDamage = v,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addNumber("ballista.ballista_arrow_damage", c -> c.ballista.ballistaArrowDamage, (c, v) -> c.ballista.ballistaArrowDamage = v,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addWeaponSection("cannon", c -> c.cannon);
        addNumber("cannon.ball_inaccuracy", c -> c.cannon.ballInaccuracy, (c, v) -> c.cannon.ballInaccuracy = v,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addNumber("cannon.ball_damage", c -> c.cannon.ballDamage, (c, v) -> c.cannon.ballDamage = v,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addNumber("cannon.crater_size", c -> c.cannon.craterSize, (c, v) -> c.cannon.craterSize = v,
                SiegeWeaponConfig.MIN_CRATER_SIZE, SiegeWeaponConfig.MAX_CRATER_SIZE);
        addNumber("cannon.recoil_distance", c -> c.cannon.recoilDistance, (c, v) -> c.cannon.recoilDistance = v,
                CannonConfig.MIN_RECOIL_DISTANCE, CannonConfig.MAX_RECOIL_DISTANCE);
        addWeaponSection("catapult", c -> c.catapult);
        addToggle("catapult.cup_seat", c -> c.catapult.cupSeat, (c, v) -> c.catapult.cupSeat = v);
        addNumber("catapult.landing_health_kept", c -> c.catapult.landingHealthKept, (c, v) -> c.catapult.landingHealthKept = v,
                CatapultConfig.MIN_LANDING_HEALTH_KEPT, CatapultConfig.MAX_LANDING_HEALTH_KEPT);
        addNumber("catapult.boulder_inaccuracy", c -> c.catapult.boulderInaccuracy, (c, v) -> c.catapult.boulderInaccuracy = v,
                SiegeWeaponConfig.MIN_INACCURACY, SiegeWeaponConfig.MAX_INACCURACY);
        addNumber("catapult.boulder_damage", c -> c.catapult.boulderDamage, (c, v) -> c.catapult.boulderDamage = v,
                SiegeWeaponConfig.MIN_DAMAGE, SiegeWeaponConfig.MAX_DAMAGE);
        addNumber("catapult.crater_size", c -> c.catapult.craterSize, (c, v) -> c.catapult.craterSize = v,
                SiegeWeaponConfig.MIN_CRATER_SIZE, SiegeWeaponConfig.MAX_CRATER_SIZE);
        addSection("repair_hammer");
        addNumber("repair_hammer.health_per_use", c -> c.repairHammer.healthPerUse, (c, v) -> c.repairHammer.healthPerUse = v,
                RepairHammerConfig.MIN_HEALTH_PER_USE, RepairHammerConfig.MAX_HEALTH_PER_USE);
        addInteger("repair_hammer.uses", c -> c.repairHammer.uses, (c, v) -> c.repairHammer.uses = v,
                RepairHammerConfig.MIN_USES, RepairHammerConfig.MAX_USES);
    }

    /**
     * Adds the header of a weapon section and the rows every weapon has: maximum health, break hardness, reload length
     * and auto reload, see {@link SiegeWeaponConfig}. The keys are {@code <name>.<setting>}.
     *
     * @param name    name of the weapon, the section key and the prefix of its setting keys
     * @param section reads the weapon's section from the edited settings
     */
    private void addWeaponSection(String name, Function<SiegeConfig, SiegeWeaponConfig> section) {
        addSection(name);
        addNumber(name + ".max_health", c -> section.apply(c).maxHealth, (c, v) -> section.apply(c).maxHealth = v,
                SiegeWeaponConfig.MIN_MAX_HEALTH, SiegeWeaponConfig.MAX_MAX_HEALTH);
        addNumber(name + ".break_hardness", c -> section.apply(c).breakHardness, (c, v) -> section.apply(c).breakHardness = v,
                SiegeWeaponConfig.MIN_BREAK_HARDNESS, SiegeWeaponConfig.MAX_BREAK_HARDNESS);
        addNumber(name + ".reload_seconds", c -> section.apply(c).reloadSeconds, (c, v) -> section.apply(c).reloadSeconds = v,
                SiegeWeaponConfig.MIN_RELOAD_SECONDS, SiegeWeaponConfig.MAX_RELOAD_SECONDS);
        addToggle(name + ".auto_reload", c -> section.apply(c).autoReload, (c, v) -> section.apply(c).autoReload = v);
    }
}
