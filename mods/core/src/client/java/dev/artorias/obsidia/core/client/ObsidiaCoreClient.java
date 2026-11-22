package dev.artorias.obsidia.core.client;

import dev.artorias.obsidia.core.client.tooltip.ItemDescriptions;
import dev.artorias.obsidia.core.model.ShapedEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;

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
     * Registers the item descriptions shown in tooltips and marks the chunks of the shaped entities loaded into the
     * client level, removing the marks of unloaded ones, see {@link ShapedEntities}.
     */
    @Override
    public void onInitializeClient() {
        ItemDescriptions.init();
        ClientEntityEvents.ENTITY_LOAD.register(ShapedEntities::onLoad);
        ClientEntityEvents.ENTITY_UNLOAD.register(ShapedEntities::onUnload);
    }
}
