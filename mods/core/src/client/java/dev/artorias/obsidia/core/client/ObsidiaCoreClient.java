package dev.artorias.obsidia.core.client;

import dev.artorias.obsidia.core.client.tooltip.ItemDescriptions;
import net.fabricmc.api.ClientModInitializer;

/**
 * Client initializer of the core: registers client features shared by every Obsidia mod.
 */
public class ObsidiaCoreClient implements ClientModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code client} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaCoreClient() {
    }

    /**
     * Registers the item descriptions shown in tooltips.
     */
    @Override
    public void onInitializeClient() {
        ItemDescriptions.init();
    }
}
