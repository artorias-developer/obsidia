package dev.artorias.obsidia.core.registry;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import net.minecraft.world.item.Item;

/**
 * Registry of the core items: crafting parts shared by the recipes of several Obsidia mods.
 */
public final class CoreItems {
    /**
     * Crafting part made of planks.
     */
    public static final Item WOODEN_BEAM = ObsidiaCore.REGISTRAR.item("wooden_beam", new Item(new Item.Properties()));

    /**
     * Crafting part made of iron.
     */
    public static final Item IRON_RING = ObsidiaCore.REGISTRAR.item("iron_ring", new Item(new Item.Properties()));

    /**
     * Crafting part made of wooden beams around an iron nugget.
     */
    public static final Item WHEEL = ObsidiaCore.REGISTRAR.item("wheel", new Item(new Item.Properties()));

    /**
     * Crafting part twisted from string.
     */
    public static final Item ROPE = ObsidiaCore.REGISTRAR.item("rope", new Item(new Item.Properties()));

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private CoreItems() {
    }

    /**
     * Registers the items and puts them into the materials section of the Obsidia creative tab.
     */
    public static void init() {
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.MATERIALS, WOODEN_BEAM, IRON_RING, WHEEL, ROPE);
    }
}
