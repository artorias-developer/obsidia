package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Registry of the mod's block entity types.
 */
public final class ModBlockEntities {
    /**
     * Block entity of the lower half of a cage.
     */
    public static final BlockEntityType<CageBlockEntity> CAGE = ObsidiaTorture.REGISTRAR.blockEntityType("cage",
            CageBlockEntity::new, ModBlocks.CAGE);

    /**
     * Prevents instantiation; the class only holds the registered block entity types.
     */
    private ModBlockEntities() {
    }

    /**
     * Loads the class, which registers the block entity types. Called by {@code ObsidiaTorture.init()} after the
     * blocks.
     */
    public static void init() {
    }
}
