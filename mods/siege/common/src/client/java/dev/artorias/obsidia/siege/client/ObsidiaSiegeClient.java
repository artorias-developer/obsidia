package dev.artorias.obsidia.siege.client;

import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.api.GuideBooks;
import dev.artorias.obsidia.core.client.config.ClientConfig;
import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.client.hud.SiegeWeaponHints;
import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.client.tooltip.SiegeWeaponTooltips;
import dev.artorias.obsidia.siege.config.SiegeConfig;
import dev.artorias.obsidia.siege.registry.ModItems;

/**
 * Common client initializer of Obsidia Siege: registers the key mappings and the ammo list in siege weapon tooltips.
 * The loader part of the mod calls it and registers the entity renderers, the particle providers, the client-side
 * siege weapon controls and breaking, the clearing of the loaded ammo render cache on disconnect and the layer drawing
 * the ropes on entangled entities through the loader.
 */
public final class ObsidiaSiegeClient {
    /**
     * Client settings of the mod, {@code config/obsidia_siege-client.json}.
     */
    public static final ConfigFile<ClientConfig> CONFIG = ClientConfig.createFile(ObsidiaSiege.MOD_ID);

    /**
     * Prevents instantiation; the class only holds the client initialization of the mod.
     */
    private ObsidiaSiegeClient() {
    }

    /**
     * Loads the client settings, registers the key mappings, the tooltip lines, the hints on the screen and the guide book. Called once by the loader part of the mod.
     */
    public static void init() {
        CONFIG.load();
        ModKeyMappings.init();
        SiegeWeaponTooltips.init();
        ActionHints.register(CONFIG, SiegeWeaponHints::collect);
        GuideBooks.register(ModItems.GUIDE, SiegeConfig.FILE, SiegeGuide::create);
    }
}
