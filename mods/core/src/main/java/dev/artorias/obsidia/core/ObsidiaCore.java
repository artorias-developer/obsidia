package dev.artorias.obsidia.core;

import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.core.registry.CoreItems;
import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common initializer of Obsidia Core, the library every Obsidia mod depends on: registers the shared creative tab and
 * the shared crafting parts.
 */
public class ObsidiaCore implements ModInitializer {
    /**
     * Mod id, also the namespace of every id and asset of the core.
     */
    public static final String MOD_ID = "obsidia_core";
    /**
     * Logger of the core.
     */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    /**
     * Registration helper of the core namespace.
     */
    public static final ModRegistrar REGISTRAR = new ModRegistrar(MOD_ID);

    /**
     * Creates the initializer. Fabric instantiates it through the {@code main} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaCore() {
    }

    /**
     * Registers the creative tab, then the core items, which put themselves at the start of the tab.
     */
    @Override
    public void onInitialize() {
        ObsidiaCreativeTab.init();
        CoreItems.init();
    }
}
