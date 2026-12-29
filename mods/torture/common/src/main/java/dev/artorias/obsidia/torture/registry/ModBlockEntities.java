package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PilloryBlockEntity;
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
     * Block entity of the main part of a pillory.
     */
    public static final BlockEntityType<PilloryBlockEntity> PILLORY = ObsidiaTorture.REGISTRAR.blockEntityType("pillory",
            PilloryBlockEntity::new, ModBlocks.PILLORY);

    /**
     * Block entity of the main part of a guillotine.
     */
    public static final BlockEntityType<GuillotineBlockEntity> GUILLOTINE = ObsidiaTorture.REGISTRAR.blockEntityType("guillotine",
            GuillotineBlockEntity::new, ModBlocks.GUILLOTINE);

    /**
     * Block entity of the main part of a gallows.
     */
    public static final BlockEntityType<GallowsBlockEntity> GALLOWS = ObsidiaTorture.REGISTRAR.blockEntityType("gallows",
            GallowsBlockEntity::new, ModBlocks.GALLOWS);

    /**
     * Block entity of the main part of a burning stake.
     */
    public static final BlockEntityType<BurningStakeBlockEntity> BURNING_STAKE = ObsidiaTorture.REGISTRAR.blockEntityType("burning_stake",
            BurningStakeBlockEntity::new, ModBlocks.BURNING_STAKE);

    /**
     * Block entity of the lowest part of an iron maiden.
     */
    public static final BlockEntityType<IronMaidenBlockEntity> IRON_MAIDEN = ObsidiaTorture.REGISTRAR.blockEntityType("iron_maiden",
            IronMaidenBlockEntity::new, ModBlocks.IRON_MAIDEN);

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
