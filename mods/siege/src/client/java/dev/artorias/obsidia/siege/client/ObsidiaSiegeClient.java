package dev.artorias.obsidia.siege.client;

import dev.artorias.obsidia.siege.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.siege.client.registry.ModKeyMappings;
import dev.artorias.obsidia.siege.client.registry.ModParticleProviders;
import dev.artorias.obsidia.siege.client.render.entity.EntangledLayer;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.LoadedAmmoLayer;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponBreaking;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.client.tooltip.SiegeWeaponTooltips;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client mod initializer: registers entity renderers, key mappings, the client-side siege weapon controls and breaking,
 * the ammo list in siege weapon tooltips, clearing of the loaded ammo render cache on disconnect and the layer drawing
 * the ropes on entangled entities.
 */
public class ObsidiaSiegeClient implements ClientModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code client} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaSiegeClient() {
    }

    /**
     * Registers client-only content. Every client registry class lives in {@code client.registry}
     * and exposes an {@code init()}.
     */
    @Override
    public void onInitializeClient() {
        ModEntityRenderers.init();
        ModParticleProviders.init();
        ModKeyMappings.init();
        SiegeWeaponControls.init();
        SiegeWeaponBreaking.init();
        LoadedAmmoLayer.init();
        EntangledLayer.init();
        SiegeWeaponTooltips.init();
    }
}
