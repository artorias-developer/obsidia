package dev.artorias.obsidia.siege.fabric;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.command.SiegeTestCommand;
import dev.artorias.obsidia.siege.entity.HiveBees;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;

/**
 * Fabric initializer of Obsidia Siege: runs the common initialization, then gives the bees released by a beehive their
 * extra goals ({@link HiveBees}) and registers the load test command, in the development environment only
 * ({@link SiegeTestCommand}).
 */
public class ObsidiaSiegeFabric implements ModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code main} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaSiegeFabric() {
    }

    /**
     * Initializes the mod and hooks it into the Fabric events.
     */
    @Override
    public void onInitialize() {
        ObsidiaSiege.init();
        ServerEntityEvents.ENTITY_LOAD.register((entity, level) -> HiveBees.onLoad(entity));

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> SiegeTestCommand.register(dispatcher));
    }
}
