package dev.artorias.obsidia.siege.quilt;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.command.SiegeTestCommand;
import dev.artorias.obsidia.siege.entity.HiveBees;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;

/**
 * Quilt initializer of Obsidia Siege: runs the common initialization, then gives the bees released by a beehive their
 * extra goals ({@link HiveBees}) and registers the load test command, in the development environment only
 * ({@link SiegeTestCommand}). Quilt Loader runs the {@code main} entrypoints with this interface; the events are those of
 * Fabric API, which runs on Quilt.
 */
@SuppressWarnings("deprecation")
public class ObsidiaSiegeQuilt implements ModInitializer {
    /**
     * Creates the initializer. Quilt instantiates it through the {@code main} entrypoint in {@code quilt.mod.json}.
     */
    public ObsidiaSiegeQuilt() {
    }

    /**
     * Initializes the mod and hooks it into the Fabric API events.
     */
    @Override
    public void onInitialize() {
        ObsidiaSiege.init();
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> HiveBees.onLoad(entity));

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> SiegeTestCommand.register(dispatcher));
    }
}
