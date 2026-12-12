package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.CageBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registry of the mod's blocks.
 */
public final class ModBlocks {
    /**
     * Ground cage, as hard as iron bars and mined like them with a pickaxe; pistons cannot move it, so its halves
     * stay together.
     */
    public static final CageBlock CAGE = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "cage",
            new CageBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS)
                    .mapColor(MapColor.METAL)
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Prevents instantiation; the class only holds the registered blocks.
     */
    private ModBlocks() {
    }

    /**
     * Loads the class, which registers the blocks. Called by {@code ObsidiaTorture.init()}.
     */
    public static void init() {
    }
}
