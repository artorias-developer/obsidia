package dev.artorias.obsidia.torture.client.config;

import dev.artorias.obsidia.core.client.config.ConfigMenuScreen;
import dev.artorias.obsidia.core.client.config.ConfigScreen;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.client.ObsidiaTortureClient;
import dev.artorias.obsidia.torture.config.BurningStakeConfig;
import dev.artorias.obsidia.torture.config.GallowsConfig;
import dev.artorias.obsidia.torture.config.PrisonBreakConfig;
import dev.artorias.obsidia.torture.config.ShacklesConfig;
import dev.artorias.obsidia.torture.config.TortureConfig;
import dev.artorias.obsidia.torture.config.WhipConfig;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.server.MinecraftServer;
import org.jetbrains.annotations.Nullable;

/**
 * Settings screen of Obsidia Torture, opened from Mod Menu: one section per device on top of the core
 * {@link ConfigScreen}.
 */
public class TortureConfigScreen extends ConfigScreen<TortureConfig> {
    /**
     * Creates the first settings screen of the mod, from which this one and the client settings open.
     *
     * @param parent screen to return to when it is closed
     * @return the screen
     */
    public static Screen createMenu(@Nullable Screen parent) {
        return new ConfigMenuScreen(parent, ObsidiaTorture.MOD_ID, ObsidiaTortureClient.CONFIG, TortureConfigScreen::new);
    }

    /**
     * Creates the screen.
     *
     * @param parent screen to return to when this one is closed
     */
    public TortureConfigScreen(@Nullable Screen parent) {
        super(parent, ObsidiaTorture.MOD_ID, TortureConfig.FILE);
    }

    /**
     * Applies a changed slowdown of the shackles to the entities already shackled in the world this client hosts
     * ({@link Shackles#onSlowdownChanged}), on the server thread. A remote server keeps its own settings.
     *
     * @param previous the settings in effect before
     * @param saved    the settings now in effect
     */
    @Override
    protected void onSaved(TortureConfig previous, TortureConfig saved) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();

        if (server != null && previous.shackles.shackledSlowdown != saved.shackles.shackledSlowdown)
            server.execute(() -> Shackles.onSlowdownChanged(server));
    }

    /**
     * Adds the shackles section with its general subsection (the health limit for capture and the slowdown of a
     * shackled entity), the cage, the pillory, the guillotine, the gallows, the burning stake and the iron maiden sections with their general
     * and escape subsections ({@link #addPrisonSection}), the gallows one also with a subsection for the choking damage and delay, the burning stake
     * one with a subsection for the fire damage and the delay until the fire reaches the prisoner, and the whip section with its strike subsection (the damage).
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
        addPrisonSection("cage", config -> config.cage);
        addPrisonSection("pillory", config -> config.pillory);
        addPrisonSection("guillotine", config -> config.guillotine);
        addPrisonSection("gallows", config -> config.gallows);
        addSubsection("gallows.choking");
        addNumber("gallows.choke_damage_percent", config -> config.gallows.chokeDamagePercent,
                (config, value) -> config.gallows.chokeDamagePercent = value, GallowsConfig.MIN_CHOKE_DAMAGE_PERCENT,
                GallowsConfig.MAX_CHOKE_DAMAGE_PERCENT);
        addNumber("gallows.choke_delay", config -> config.gallows.chokeDelay, (config, value) -> config.gallows.chokeDelay = value,
                GallowsConfig.MIN_CHOKE_DELAY, GallowsConfig.MAX_CHOKE_DELAY);
        addPrisonSection("burning_stake", config -> config.burningStake);
        addSubsection("burning_stake.fire");
        addNumber("burning_stake.fire_damage_percent", config -> config.burningStake.fireDamagePercent,
                (config, value) -> config.burningStake.fireDamagePercent = value, BurningStakeConfig.MIN_FIRE_DAMAGE_PERCENT,
                BurningStakeConfig.MAX_FIRE_DAMAGE_PERCENT);
        addNumber("burning_stake.ignite_delay", config -> config.burningStake.igniteDelay,
                (config, value) -> config.burningStake.igniteDelay = value, BurningStakeConfig.MIN_IGNITE_DELAY, BurningStakeConfig.MAX_IGNITE_DELAY);
        addPrisonSection("iron_maiden", config -> config.ironMaiden);
        addSection("whip");
        addSubsection("whip.strike");
        addNumber("whip.damage", config -> config.whip.damage, (config, value) -> config.whip.damage = value,
                WhipConfig.MIN_DAMAGE, WhipConfig.MAX_DAMAGE);
    }

    /**
     * Adds the section of a prison block with its general subsection (whether it can be broken and the break hardness
     * while empty and while occupied) and, below it, the one about getting out alone (how long it takes and the wait after
     * a failed attempt), see {@link PrisonBreakConfig}. The keys are {@code <name>.<setting>}.
     *
     * @param name    name of the block, the section key and the prefix of its setting keys
     * @param section reads the block's section from the edited settings
     */
    private void addPrisonSection(String name, Function<TortureConfig, PrisonBreakConfig> section) {
        addSection(name);
        addSubsection("general");
        addToggle(name + ".breakable", config -> section.apply(config).breakable, (config, value) -> section.apply(config).breakable = value);
        addNumber(name + ".break_hardness", config -> section.apply(config).breakHardness,
                (config, value) -> section.apply(config).breakHardness = value, PrisonBreakConfig.MIN_BREAK_HARDNESS,
                PrisonBreakConfig.MAX_BREAK_HARDNESS);
        addNumber(name + ".occupied_break_hardness", config -> section.apply(config).occupiedBreakHardness,
                (config, value) -> section.apply(config).occupiedBreakHardness = value, PrisonBreakConfig.MIN_BREAK_HARDNESS,
                PrisonBreakConfig.MAX_BREAK_HARDNESS);
        addSubsection("escape");
        addNumber(name + ".escape_time", config -> section.apply(config).escapeTime,
                (config, value) -> section.apply(config).escapeTime = value, PrisonBreakConfig.MIN_ESCAPE_TIME, PrisonBreakConfig.MAX_ESCAPE_TIME);
        addNumber(name + ".escape_cooldown", config -> section.apply(config).escapeCooldown,
                (config, value) -> section.apply(config).escapeCooldown = value, PrisonBreakConfig.MIN_ESCAPE_COOLDOWN,
                PrisonBreakConfig.MAX_ESCAPE_COOLDOWN);
        addToggle(name + ".mob_escape", config -> section.apply(config).mobEscape, (config, value) -> section.apply(config).mobEscape = value);
        addInteger(name + ".mob_escape_chance", config -> section.apply(config).mobEscapeChance,
                (config, value) -> section.apply(config).mobEscapeChance = value, PrisonBreakConfig.MIN_MOB_ESCAPE_CHANCE,
                PrisonBreakConfig.MAX_MOB_ESCAPE_CHANCE);
    }
}
