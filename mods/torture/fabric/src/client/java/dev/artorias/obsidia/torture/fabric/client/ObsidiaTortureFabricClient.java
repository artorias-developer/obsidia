package dev.artorias.obsidia.torture.fabric.client;

import dev.artorias.obsidia.torture.client.ObsidiaTortureClient;
import dev.artorias.obsidia.torture.client.registry.ModBlockEntityRenderers;
import dev.artorias.obsidia.torture.client.render.entity.ShacklesLayer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Fabric client initializer of Obsidia Torture: runs the common client initialization, registers the block entity
 * renderers and adds the layer of worn shackles.
 */
public class ObsidiaTortureFabricClient implements ClientModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code client} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaTortureFabricClient() {
    }

    /**
     * Initializes the client side of the mod: the common client initialization runs, then the block entity renderers
     * go to vanilla's registration, which Fabric API opens to mods, and the layer
     * of worn shackles to every living entity renderer, players included.
     */
    @Override
    public void onInitializeClient() {
        ObsidiaTortureClient.init();
        ModBlockEntityRenderers.register(BlockEntityRenderers::register);
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) ->
                helper.register(ShacklesLayer.forRenderer(renderer)));
    }
}
