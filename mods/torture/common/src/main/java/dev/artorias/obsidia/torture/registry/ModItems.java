package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;

/**
 * Registry of the mod's items.
 */
public final class ModItems {
    /**
     * Item that places a cage.
     */
    public static final BlockItem CAGE = ObsidiaTorture.REGISTRAR.item("cage", new BlockItem(ModBlocks.CAGE, new Item.Properties()));

    /**
     * Prevents instantiation; the class only holds the registered items.
     */
    private ModItems() {
    }

    /**
     * Loads the class, which registers the items, and adds them to the Obsidia tab. Called by
     * {@code ObsidiaTorture.init()} after the blocks.
     */
    public static void init() {
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.BLOCKS, CAGE);
    }
}
