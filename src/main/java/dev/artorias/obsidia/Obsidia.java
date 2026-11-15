package dev.artorias.obsidia;

import dev.artorias.obsidia.config.ObsidiaConfig;
import dev.artorias.obsidia.registry.ModCreativeTabs;
import dev.artorias.obsidia.registry.ModEntities;
import dev.artorias.obsidia.registry.ModItems;
import dev.artorias.obsidia.registry.ModPayloads;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common mod initializer: loads the settings, registers entities, items, creative tabs and network payloads, and holds the mod id and logger.
 */
public class Obsidia implements ModInitializer {
    /**
     * Mod id, also the namespace of every registered id and asset.
     */
    public static final String MOD_ID = "obsidia";
    /**
     * Logger of the mod.
     */
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Creates the initializer. Fabric instantiates it through the {@code main} entrypoint in {@code fabric.mod.json}.
     */
    public Obsidia() {
    }

    /**
     * Loads the settings from {@code config/obsidia.json}, then registers all content. Every registry class lives in
     * {@code registry} and exposes an {@code init()}. Entities go first because items reference their types.
     */
    @Override
    public void onInitialize() {
        ObsidiaConfig.load();
        ModEntities.init();
        ModItems.init();
        ModCreativeTabs.init();
        ModPayloads.init();
    }

    /**
     * Builds an id in the mod namespace.
     *
     * @param path lower snake case path of the id
     * @return a resource location in the mod namespace
     */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
