package dev.artorias.obsidia.furniture.fabric;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.command.ShowroomCommand;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;

/**
 * Fabric initializer of Obsidia Furniture.
 */
public class ObsidiaFurnitureFabric implements ModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code main} entrypoint.
     */
    public ObsidiaFurnitureFabric() {
    }

    /**
     * Initializes the mod and, in the development environment, adds its test command.
     */
    @Override
    public void onInitialize() {
        ObsidiaFurniture.init();

        if (ObsidiaPlatform.INSTANCE.isDevelopmentEnvironment())
            CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> ShowroomCommand.register(dispatcher));
    }
}
