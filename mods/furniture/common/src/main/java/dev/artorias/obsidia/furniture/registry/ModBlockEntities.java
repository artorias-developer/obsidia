package dev.artorias.obsidia.furniture.registry;

import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.entity.ClothBlockEntity;
import java.util.stream.Stream;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Registry of the mod's block entity types.
 */
public final class ModBlockEntities {
    /**
     * Colour of the cloth on a table.
     */
    public static final BlockEntityType<ClothBlockEntity> CLOTH = ObsidiaFurniture.REGISTRAR.blockEntityType("cloth", ClothBlockEntity::new,
            Stream.concat(ModBlocks.TABLES.values().stream(), ModBlocks.FEAST_TABLES.values().stream()).toArray(Block[]::new));

    /**
     * Prevents instantiation; the class only holds the registered block entity type.
     */
    private ModBlockEntities() {
    }

    /**
     * Loads the class, which registers the block entity type. Called by {@code ObsidiaFurniture.init()} after the blocks.
     */
    public static void init() {
    }
}
