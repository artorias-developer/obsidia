package dev.artorias.obsidia.torture.fabric.client;

import dev.artorias.obsidia.torture.client.registry.ModBlockEntityRenderers;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Fabric client initializer of Obsidia Torture: registers the block entity renderers.
 */
public class ObsidiaTortureFabricClient implements ClientModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code client} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaTortureFabricClient() {
    }

    /**
     * Initializes the client side of the mod: the block entity renderers go to vanilla's registration, which
     * Fabric API opens to mods.
     */
    @Override
    public void onInitializeClient() {
        ModBlockEntityRenderers.register(BlockEntityRenderers::register);
    }
}
