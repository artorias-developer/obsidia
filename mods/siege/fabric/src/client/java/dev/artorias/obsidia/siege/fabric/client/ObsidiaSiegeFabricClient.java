package dev.artorias.obsidia.siege.fabric.client;

import dev.artorias.obsidia.siege.client.ObsidiaSiegeClient;
import dev.artorias.obsidia.siege.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.siege.client.render.entity.EntangledLayer;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.LoadedAmmoLayer;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponBreaking;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;

/**
 * Fabric client initializer of Obsidia Siege: runs the common client initialization, then registers the entity
 * renderers, the particle providers, the client-side siege weapon controls and breaking, the clearing of the loaded
 * ammo render cache on disconnect and the layer drawing the ropes on entangled entities.
 */
public class ObsidiaSiegeFabricClient implements ClientModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code client} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaSiegeFabricClient() {
    }

    /**
     * Initializes the client side of the mod and hooks it into the Fabric events. The controls run at the start of
     * every client tick, before vanilla processes key clicks; breaking at the end, after the crosshair target is
     * updated. The layer goes to every living entity renderer, players included.
     */
    @Override
    public void onInitializeClient() {
        ModEntityRenderers.register(EntityRendererRegistry::register);
        ModParticleProviders.init();
        ObsidiaSiegeClient.init();
        ClientTickEvents.START_CLIENT_TICK.register(SiegeWeaponControls::tick);
        ClientTickEvents.END_CLIENT_TICK.register(SiegeWeaponBreaking::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            SiegeWeaponBreaking.onDisconnect();
            LoadedAmmoLayer.clearDummies();
        });
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) ->
                helper.register(EntangledLayer.forRenderer(renderer)));
    }
}
