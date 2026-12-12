package dev.artorias.obsidia.torture.fabric;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.fabricmc.api.ModInitializer;

/**
 * Fabric initializer of Obsidia Torture: runs the common initialization.
 */
public class ObsidiaTortureFabric implements ModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code main} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaTortureFabric() {
    }

    /**
     * Initializes the mod.
     */
    @Override
    public void onInitialize() {
        ObsidiaTorture.init();
    }
}
