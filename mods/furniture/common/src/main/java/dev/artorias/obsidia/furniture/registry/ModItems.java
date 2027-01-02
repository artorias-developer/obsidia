package dev.artorias.obsidia.furniture.registry;

import dev.artorias.obsidia.core.api.GuideBookItem;
import dev.artorias.obsidia.core.api.ItemVariants;
import dev.artorias.obsidia.core.api.ObsidiaCreativeTab;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.TableCover;
import dev.artorias.obsidia.furniture.item.TableClothItem;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Registry of the mod's items.
 */
public final class ModItems {
    /**
     * Guide book of the mod, only in the creative tab.
     */
    public static final GuideBookItem GUIDE = ObsidiaFurniture.REGISTRAR.item("guide",
            new GuideBookItem(new Item.Properties().stacksTo(1), null));

    /**
     * The runners and tablecloths by what they look like on a table, in the order of the creative tab.
     */
    public static final Map<TableCover, TableClothItem> CLOTHS = new EnumMap<>(TableCover.class);

    /**
     * Prevents instantiation; the class only registers the items.
     */
    private ModItems() {
    }

    /**
     * Registers the item of every block and the cloths and adds them to the Obsidia tab, each cloth as one slot with all its colours. Called by {@code ObsidiaFurniture.init()} after the blocks.
     */
    public static void init() {
        ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.GUIDES, GUIDE);
        for (Block block : ModBlocks.getAll()) {
            ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.BLOCKS, ObsidiaFurniture.REGISTRAR.item(
                    BuiltInRegistries.BLOCK.getKey(block).getPath(), new BlockItem(block, new Item.Properties())));
        }

        for (TableCover cover : TableCover.values()) {
            if (cover == TableCover.NONE)
                continue;

            TableClothItem cloth = ObsidiaFurniture.REGISTRAR.item(cover.getSerializedName(), new TableClothItem(new Item.Properties(), cover));

            CLOTHS.put(cover, cloth);
            ObsidiaCreativeTab.add(ObsidiaCreativeTab.Section.BLOCKS, cloth);
            ItemVariants.register(cloth, cloth::createAll);
        }
    }
}
