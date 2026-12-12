package dev.artorias.obsidia.torture;

import dev.artorias.obsidia.core.api.ModRegistrar;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import dev.artorias.obsidia.torture.registry.ModItems;

/**
 * Common initializer of Obsidia Torture: registers the blocks, block entity types and items, and holds the mod id and
 * the registration helper. The loader part of the mod calls it.
 */
public final class ObsidiaTorture {
    /**
     * Mod id, also the namespace of every registered id and asset.
     */
    public static final String MOD_ID = "obsidia_torture";
    /**
     * Registration helper of the mod namespace.
     */
    public static final ModRegistrar REGISTRAR = new ModRegistrar(MOD_ID);

    /**
     * Prevents instantiation; the class only holds the constants and the initialization of the mod.
     */
    private ObsidiaTorture() {
    }

    /**
     * Registers all content of the mod. Every registry class lives in {@code registry} and exposes an {@code init()}.
     * Blocks go first, because the block entity types and the items reference them; the items add themselves to the
     * Obsidia creative tab. Called once by the loader part of the mod.
     */
    public static void init() {
        ModBlocks.init();
        ModBlockEntities.init();
        ModItems.init();
    }
}
