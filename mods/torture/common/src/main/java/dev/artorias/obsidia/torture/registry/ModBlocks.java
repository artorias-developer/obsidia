package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.block.IronMaidenBlock;
import dev.artorias.obsidia.torture.block.PilloryBlock;
import dev.artorias.obsidia.torture.config.BurningStakeConfig;
import dev.artorias.obsidia.torture.config.CageConfig;
import dev.artorias.obsidia.torture.config.GallowsConfig;
import dev.artorias.obsidia.torture.config.GuillotineConfig;
import dev.artorias.obsidia.torture.config.IronMaidenConfig;
import dev.artorias.obsidia.torture.config.PilloryConfig;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

/**
 * Registry of the mod's blocks.
 */
public final class ModBlocks {
    private static final float RESISTANCE = 6.0F;

    /**
     * Cage; a pickaxe only breaks it faster, it drops with any tool. Pistons cannot move
     * it, so its parts stay together.
     */
    public static final CageBlock CAGE = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "cage",
            new CageBlock(BlockBehaviour.Properties.of()
                    .strength(CageConfig.DEFAULT_BREAK_HARDNESS, RESISTANCE)
                    .sound(SoundType.METAL)
                    .noOcclusion()
                    .mapColor(MapColor.METAL)
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Pillory, a wooden frame mined with an axe, as hard as the cage by default; pistons cannot move it, so its parts
     * stay together.
     */
    public static final PilloryBlock PILLORY = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "pillory",
            new PilloryBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                    .strength(PilloryConfig.DEFAULT_BREAK_HARDNESS, RESISTANCE)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Guillotine, a wooden frame mined with an axe, as hard as the cage by default; pistons cannot move it, so its
     * parts stay together.
     */
    public static final GuillotineBlock GUILLOTINE = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "guillotine",
            new GuillotineBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                    .strength(GuillotineConfig.DEFAULT_BREAK_HARDNESS, RESISTANCE)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Gallows, a wooden frame mined with an axe, as hard as the cage by default; pistons cannot move it, so its parts
     * stay together.
     */
    public static final GallowsBlock GALLOWS = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "gallows",
            new GallowsBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                    .strength(GallowsConfig.DEFAULT_BREAK_HARDNESS, RESISTANCE)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Burning stake, a post in a pyre mined with an axe, as hard as the cage by default, giving light while it burns;
     * pistons cannot move it, so its parts stay together.
     */
    public static final BurningStakeBlock BURNING_STAKE = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "burning_stake",
            new BurningStakeBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.OAK_PLANKS)
                    .strength(BurningStakeConfig.DEFAULT_BREAK_HARDNESS, RESISTANCE)
                    .lightLevel(BurningStakeBlock::getLight)
                    .noOcclusion()
                    .pushReaction(PushReaction.BLOCK)));

    /**
     * Iron maiden; a pickaxe only breaks it faster, it drops with any tool, as hard as the cage by default. Pistons cannot
     * move it, so its parts stay together.
     */
    public static final IronMaidenBlock IRON_MAIDEN = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.BLOCK, "iron_maiden",
            new IronMaidenBlock(BlockBehaviour.Properties.of()
                    .strength(IronMaidenConfig.DEFAULT_BREAK_HARDNESS, RESISTANCE)
                    .sound(SoundType.METAL)
                    .noOcclusion()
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
