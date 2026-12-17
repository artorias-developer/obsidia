package dev.artorias.obsidia.torture.client.config;

import dev.artorias.obsidia.core.client.config.ConfigScreen;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.config.CageConfig;
import dev.artorias.obsidia.torture.config.GuillotineConfig;
import dev.artorias.obsidia.torture.config.PilloryConfig;
import dev.artorias.obsidia.torture.config.ShacklesConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.config.WhipConfig;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

/**
 * Settings screen of Obsidia Torture, opened from Mod Menu: one section per device on top of the core
 * {@link ConfigScreen}.
 */
public class TortureConfigScreen extends ConfigScreen<TortureConfig> {
    /**
     * Creates the screen.
     *
     * @param parent screen to return to when this one is closed
     */
    public TortureConfigScreen(@Nullable Screen parent) {
        super(parent, ObsidiaTorture.MOD_ID, TortureConfig.FILE);
    }

    /**
     * Adds the shackles section with its general subsection (the health limit for capture and the slowdown of a
     * shackled entity), the cage, the pillory and the guillotine sections with their general subsections (whether it can be broken and the break hardness) and the whip section with
     * its general subsection (the damage).
     */
    @Override
    protected void addSettings() {
        addSection("shackles");
        addSubsection("general");
        addInteger("shackles.capture_health_percent", config -> config.shackles.captureHealthPercent,
                (config, value) -> config.shackles.captureHealthPercent = value, ShacklesConfig.MIN_CAPTURE_HEALTH_PERCENT,
                ShacklesConfig.MAX_CAPTURE_HEALTH_PERCENT);
        addInteger("shackles.shackled_slowdown", config -> config.shackles.shackledSlowdown,
                (config, value) -> config.shackles.shackledSlowdown = value, ShacklesConfig.MIN_SHACKLED_SLOWDOWN,
                ShacklesConfig.MAX_SHACKLED_SLOWDOWN);
        addSection("cage");
        addSubsection("general");
        addToggle("cage.breakable", config -> config.cage.breakable, (config, value) -> config.cage.breakable = value);
        addNumber("cage.break_hardness", config -> config.cage.breakHardness, (config, value) -> config.cage.breakHardness = value,
                CageConfig.MIN_BREAK_HARDNESS, CageConfig.MAX_BREAK_HARDNESS);
        addSection("pillory");
        addSubsection("general");
        addToggle("pillory.breakable", config -> config.pillory.breakable, (config, value) -> config.pillory.breakable = value);
        addNumber("pillory.break_hardness", config -> config.pillory.breakHardness, (config, value) -> config.pillory.breakHardness = value,
                PilloryConfig.MIN_BREAK_HARDNESS, PilloryConfig.MAX_BREAK_HARDNESS);
        addSection("guillotine");
        addSubsection("general");
        addToggle("guillotine.breakable", config -> config.guillotine.breakable, (config, value) -> config.guillotine.breakable = value);
        addNumber("guillotine.break_hardness", config -> config.guillotine.breakHardness, (config, value) -> config.guillotine.breakHardness = value,
                GuillotineConfig.MIN_BREAK_HARDNESS, GuillotineConfig.MAX_BREAK_HARDNESS);
        addSection("whip");
        addSubsection("general");
        addNumber("whip.damage", config -> config.whip.damage, (config, value) -> config.whip.damage = value,
                WhipConfig.MIN_DAMAGE, WhipConfig.MAX_DAMAGE);
    }
}
