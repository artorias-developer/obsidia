package dev.artorias.obsidia.core.quilt;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.block.BlockDamage;
import dev.artorias.obsidia.core.model.ShapedEntities;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;

/**
 * Quilt initializer of Obsidia Core: runs the common initialization, then resends the block damage cracks at the end
 * of every level tick and marks the chunks of the shaped entities loaded into every server level, removing the marks
 * of unloaded ones. Quilt Loader runs the {@code main} entrypoints with this interface; the events are those of
 * Fabric API, which runs on Quilt.
 */
@SuppressWarnings("deprecation")
public class ObsidiaCoreQuilt implements ModInitializer {
    /**
     * Creates the initializer. Quilt instantiates it through the {@code main} entrypoint in {@code quilt.mod.json}.
     */
    public ObsidiaCoreQuilt() {
    }

    /**
     * Initializes the core and hooks it into the Fabric API events.
     */
    @Override
    public void onInitialize() {
        ObsidiaCore.init();
        ServerTickEvents.END_WORLD_TICK.register(level -> BlockDamage.of(level).tick());
        ServerEntityEvents.ENTITY_LOAD.register(ShapedEntities::onLoad);
        ServerEntityEvents.ENTITY_UNLOAD.register(ShapedEntities::onUnload);
    }
}
