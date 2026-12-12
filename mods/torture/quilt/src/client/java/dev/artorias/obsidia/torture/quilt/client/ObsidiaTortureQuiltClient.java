package dev.artorias.obsidia.torture.quilt.client;

import dev.artorias.obsidia.torture.client.registry.ModBlockEntityRenderers;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Quilt client initializer of Obsidia Torture: registers the block entity renderers.
 */
public class ObsidiaTortureQuiltClient implements ClientModInitializer {
    /**
     * Creates the initializer. Quilt instantiates it through the {@code client} entrypoint in {@code quilt.mod.json}.
     */
    public ObsidiaTortureQuiltClient() {
    }

    /**
     * Initializes the client side of the mod: the block entity renderers go to vanilla's registration, which
     * Fabric API (which runs on Quilt) opens to mods.
     */
    @Override
    public void onInitializeClient() {
        ModBlockEntityRenderers.register(BlockEntityRenderers::register);
    }
}
