package dev.artorias.obsidia.siege.client.config;

import dev.artorias.obsidia.core.client.config.ConfigScreen;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.config.BallistaConfig;
import dev.artorias.obsidia.siege.config.CannonConfig;
import dev.artorias.obsidia.siege.config.CatapultConfig;
import dev.artorias.obsidia.siege.config.RepairHammerConfig;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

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
        addSection("ballista");
        addNumber("ballista.max_health", c -> c.ballista.maxHealth, (c, v) -> c.ballista.maxHealth = v,
                BallistaConfig.MIN_MAX_HEALTH, BallistaConfig.MAX_MAX_HEALTH);
        addNumber("ballista.break_hardness", c -> c.ballista.breakHardness, (c, v) -> c.ballista.breakHardness = v,
                BallistaConfig.MIN_BREAK_HARDNESS, BallistaConfig.MAX_BREAK_HARDNESS);
        addNumber("ballista.reload_seconds", c -> c.ballista.reloadSeconds, (c, v) -> c.ballista.reloadSeconds = v,
                BallistaConfig.MIN_RELOAD_SECONDS, BallistaConfig.MAX_RELOAD_SECONDS);
        addToggle("ballista.auto_reload", c -> c.ballista.autoReload, (c, v) -> c.ballista.autoReload = v);
        addNumber("ballista.bolt_speed", c -> c.ballista.boltSpeed, (c, v) -> c.ballista.boltSpeed = v,
                BallistaConfig.MIN_BOLT_SPEED, BallistaConfig.MAX_BOLT_SPEED);
        addNumber("ballista.bolt_inaccuracy", c -> c.ballista.boltInaccuracy, (c, v) -> c.ballista.boltInaccuracy = v,
                BallistaConfig.MIN_BOLT_INACCURACY, BallistaConfig.MAX_BOLT_INACCURACY);
        addNumber("ballista.arrow_damage", c -> c.ballista.arrowDamage, (c, v) -> c.ballista.arrowDamage = v,
                BallistaConfig.MIN_DAMAGE, BallistaConfig.MAX_DAMAGE);
        addNumber("ballista.ballista_arrow_damage", c -> c.ballista.ballistaArrowDamage, (c, v) -> c.ballista.ballistaArrowDamage = v,
                BallistaConfig.MIN_DAMAGE, BallistaConfig.MAX_DAMAGE);
        addSection("cannon");
        addNumber("cannon.max_health", c -> c.cannon.maxHealth, (c, v) -> c.cannon.maxHealth = v,
                CannonConfig.MIN_MAX_HEALTH, CannonConfig.MAX_MAX_HEALTH);
        addNumber("cannon.break_hardness", c -> c.cannon.breakHardness, (c, v) -> c.cannon.breakHardness = v,
                CannonConfig.MIN_BREAK_HARDNESS, CannonConfig.MAX_BREAK_HARDNESS);
        addNumber("cannon.reload_seconds", c -> c.cannon.reloadSeconds, (c, v) -> c.cannon.reloadSeconds = v,
                CannonConfig.MIN_RELOAD_SECONDS, CannonConfig.MAX_RELOAD_SECONDS);
        addToggle("cannon.auto_reload", c -> c.cannon.autoReload, (c, v) -> c.cannon.autoReload = v);
        addNumber("cannon.ball_speed", c -> c.cannon.ballSpeed, (c, v) -> c.cannon.ballSpeed = v,
                CannonConfig.MIN_BALL_SPEED, CannonConfig.MAX_BALL_SPEED);
        addNumber("cannon.ball_inaccuracy", c -> c.cannon.ballInaccuracy, (c, v) -> c.cannon.ballInaccuracy = v,
                CannonConfig.MIN_BALL_INACCURACY, CannonConfig.MAX_BALL_INACCURACY);
        addNumber("cannon.ball_damage", c -> c.cannon.ballDamage, (c, v) -> c.cannon.ballDamage = v,
                CannonConfig.MIN_DAMAGE, CannonConfig.MAX_DAMAGE);
        addNumber("cannon.crater_size", c -> c.cannon.craterSize, (c, v) -> c.cannon.craterSize = v,
                CannonConfig.MIN_CRATER_SIZE, CannonConfig.MAX_CRATER_SIZE);
        addNumber("cannon.recoil_distance", c -> c.cannon.recoilDistance, (c, v) -> c.cannon.recoilDistance = v,
                CannonConfig.MIN_RECOIL_DISTANCE, CannonConfig.MAX_RECOIL_DISTANCE);
        addSection("catapult");
        addNumber("catapult.max_health", c -> c.catapult.maxHealth, (c, v) -> c.catapult.maxHealth = v,
                CatapultConfig.MIN_MAX_HEALTH, CatapultConfig.MAX_MAX_HEALTH);
        addNumber("catapult.break_hardness", c -> c.catapult.breakHardness, (c, v) -> c.catapult.breakHardness = v,
                CatapultConfig.MIN_BREAK_HARDNESS, CatapultConfig.MAX_BREAK_HARDNESS);
        addNumber("catapult.reload_seconds", c -> c.catapult.reloadSeconds, (c, v) -> c.catapult.reloadSeconds = v,
                CatapultConfig.MIN_RELOAD_SECONDS, CatapultConfig.MAX_RELOAD_SECONDS);
        addToggle("catapult.auto_reload", c -> c.catapult.autoReload, (c, v) -> c.catapult.autoReload = v);
        addToggle("catapult.cup_seat", c -> c.catapult.cupSeat, (c, v) -> c.catapult.cupSeat = v);
        addNumber("catapult.landing_health_kept", c -> c.catapult.landingHealthKept, (c, v) -> c.catapult.landingHealthKept = v,
                CatapultConfig.MIN_LANDING_HEALTH_KEPT, CatapultConfig.MAX_LANDING_HEALTH_KEPT);
        addNumber("catapult.min_boulder_speed", c -> c.catapult.minBoulderSpeed, (c, v) -> c.catapult.minBoulderSpeed = v,
                CatapultConfig.MIN_BOULDER_SPEED, CatapultConfig.MAX_BOULDER_SPEED);
        addNumber("catapult.max_boulder_speed", c -> c.catapult.maxBoulderSpeed, (c, v) -> c.catapult.maxBoulderSpeed = v,
                CatapultConfig.MIN_BOULDER_SPEED, CatapultConfig.MAX_BOULDER_SPEED);
        addNumber("catapult.boulder_inaccuracy", c -> c.catapult.boulderInaccuracy, (c, v) -> c.catapult.boulderInaccuracy = v,
                CatapultConfig.MIN_BOULDER_INACCURACY, CatapultConfig.MAX_BOULDER_INACCURACY);
        addNumber("catapult.boulder_damage", c -> c.catapult.boulderDamage, (c, v) -> c.catapult.boulderDamage = v,
                CatapultConfig.MIN_DAMAGE, CatapultConfig.MAX_DAMAGE);
        addNumber("catapult.crater_size", c -> c.catapult.craterSize, (c, v) -> c.catapult.craterSize = v,
                CatapultConfig.MIN_CRATER_SIZE, CatapultConfig.MAX_CRATER_SIZE);
        addSection("repair_hammer");
        addNumber("repair_hammer.health_per_use", c -> c.repairHammer.healthPerUse, (c, v) -> c.repairHammer.healthPerUse = v,
                RepairHammerConfig.MIN_HEALTH_PER_USE, RepairHammerConfig.MAX_HEALTH_PER_USE);
        addNumber("repair_hammer.uses", c -> c.repairHammer.uses, (c, v) -> c.repairHammer.uses = v,
                RepairHammerConfig.MIN_USES, RepairHammerConfig.MAX_USES);
    }
}
