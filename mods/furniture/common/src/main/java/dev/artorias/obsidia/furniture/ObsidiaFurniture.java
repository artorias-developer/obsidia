package dev.artorias.obsidia.furniture;

import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.furniture.registry.ModBlockEntities;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModEntities;
import dev.artorias.obsidia.furniture.registry.ModItems;
import dev.artorias.obsidia.furniture.registry.ModRecipeSerializers;

/**
 * Common initializer of Obsidia Furniture, holds the mod id and the registration helper.
 */
public final class ObsidiaFurniture {
    /**
     * Mod id, also the namespace of every registered id and asset.
     */
    public static final String MOD_ID = "obsidia_furniture";
    /**
     * Registration helper of the mod namespace.
     */
    public static final ModRegistrar REGISTRAR = new ModRegistrar(MOD_ID);

    /**
     * Prevents instantiation; the class only holds the constants and the initialization of the mod.
     */
    private ObsidiaFurniture() {
    }

    /**
     * Registers all content, the blocks before their items. Called once by the loader part of the mod.
     */
    public static void init() {
        ModBlocks.init();
        ModBlockEntities.init();
        ModEntities.init();
        ModItems.init();
        ModRecipeSerializers.init();
    }
}
