package dev.artorias.obsidia.furniture.client;

import dev.artorias.obsidia.core.client.guide.Guide;
import dev.artorias.obsidia.core.client.guide.GuideEntry;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModItems;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

/**
 * Content of the guide book of the mod: sitting, joining and laying cloths, a gallery with the recipes for every kind of furniture and the cloths.
 */
final class FurnitureGuide {
    private static final int ACCENT = 0x2F5A39;
    private static final DyeColor CLOTH_COLOR = DyeColor.RED;

    /**
     * Prevents instantiation; the class only creates the guide.
     */
    private FurnitureGuide() {
    }

    /**
     * Creates the guide.
     *
     * @return the guide
     */
    static Guide create() {
        Options options = Minecraft.getInstance().options;
        Guide guide = new Guide(ObsidiaFurniture.REGISTRAR, ACCENT);

        guide.integrations();
        guide.chapter("usage", Items.OAK_PLANKS)
                .section("sitting")
                .key("sit", options.keyUse)
                .key("stand", options.keyShift)
                .section("woods")
                .point("construction")
                .section("placing")
                .point("space")
                .point("tables")
                .point("benches");
        guide.beginGroup();
        addKind(guide, "armchairs", ModBlocks.ARMCHAIRS.values());
        addKind(guide, "chairs", ModBlocks.CHAIRS.values());
        addKind(guide, "stools", ModBlocks.STOOLS.values());
        addKind(guide, "benches", ModBlocks.BENCHES.values());
        addKind(guide, "tables", ModBlocks.TABLES.values());
        addKind(guide, "feast_tables", ModBlocks.FEAST_TABLES.values());
        guide.chapter("cloths", ModItems.CLOTHS.values().iterator().next())
                .gallery(getCloths())
                .controls()
                .key("cover", options.keyUse)
                .key("dye", options.keyUse)
                .key("uncover", options.keyUse)
                .galleryRecipe()
                .features()
                .point("runner")
                .point("tablecloth")
                .point("joined")
                .point("colors");
        guide.recipes().materials();
        return guide;
    }

    /**
     * Adds the chapter of one kind of furniture with a piece of every tree.
     *
     * @param guide  the guide
     * @param name   name of the chapter
     * @param pieces the pieces
     */
    private static void addKind(Guide guide, String name, Collection<? extends Block> pieces) {
        guide.chapter(name, pieces.iterator().next())
                .gallery(pieces.stream().map(GuideEntry::of).toList())
                .text("about")
                .galleryRecipe();
    }

    /**
     * Creates the entries of the cloths, all in one colour with the recipe of that colour.
     *
     * @return an entry for every pattern of the runners and the tablecloths
     */
    private static List<GuideEntry> getCloths() {
        return ModItems.CLOTHS.values().stream()
                .map(cloth -> new GuideEntry(cloth.create(CLOTH_COLOR),
                        ObsidiaFurniture.REGISTRAR.id(CLOTH_COLOR.getName() + "_" + BuiltInRegistries.ITEM.getKey(cloth).getPath())))
                .toList();
    }
}
