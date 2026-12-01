package dev.artorias.obsidia.siege.client;

import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.client.tooltip.SiegeWeaponTooltips;

/**
 * Common client initializer of Obsidia Siege: registers the key mappings and the ammo list in siege weapon tooltips.
 * The loader part of the mod calls it and registers the entity renderers, the particle providers, the client-side
 * siege weapon controls and breaking, the clearing of the loaded ammo render cache on disconnect and the layer drawing
 * the ropes on entangled entities through the loader.
 */
public final class ObsidiaSiegeClient {
    /**
     * Prevents instantiation; the class only holds the client initialization of the mod.
     */
    private ObsidiaSiegeClient() {
    }

    /**
     * Registers the key mappings and the tooltip lines. Called once by the loader part of the mod.
     */
    public static void init() {
        ModKeyMappings.init();
        SiegeWeaponTooltips.init();
    }
}
