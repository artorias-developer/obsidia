package dev.artorias.obsidia.core;

import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.core.api.ObsidiaNetworking;
import dev.artorias.obsidia.core.network.OpenGuidePayload;
import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.core.registry.CoreRecipeSerializers;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common initializer of Obsidia Core, the library every Obsidia mod depends on: registers the shared creative tab,
 * the shared crafting parts and the shared recipe types. The loader part of the core calls it and hooks the block
 * damage of every level and the count of shaped entities into the loader's events.
 */
public final class ObsidiaCore {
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
     * Prevents instantiation; the class only holds the constants and the initialization of the core.
     */
    private ObsidiaCore() {
    }

    /**
     * Registers the creative tab, then the core items, which put themselves at the start of the tab, then the recipe
     * serializers and the payload that opens the guide books. Called once by the loader part of the core.
     */
    public static void init() {
        ObsidiaCreativeTab.init();
        CoreItems.init();
        CoreRecipeSerializers.init();
        ObsidiaNetworking.registerClientbound(OpenGuidePayload.TYPE, OpenGuidePayload.CODEC);
    }
}
