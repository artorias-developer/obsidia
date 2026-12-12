package dev.artorias.obsidia.torture.quilt;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.fabricmc.api.ModInitializer;

/**
 * Quilt initializer of Obsidia Torture: runs the common initialization. Quilt Loader runs the {@code main}
 * entrypoints with this interface.
 */
public class ObsidiaTortureQuilt implements ModInitializer {
    /**
     * Creates the initializer. Quilt instantiates it through the {@code main} entrypoint in {@code quilt.mod.json}.
     */
    public ObsidiaTortureQuilt() {
    }

    /**
     * Initializes the mod.
     */
    @Override
    public void onInitialize() {
        ObsidiaTorture.init();
    }
}
