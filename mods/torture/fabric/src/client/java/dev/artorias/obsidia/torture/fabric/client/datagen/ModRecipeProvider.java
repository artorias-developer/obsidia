package dev.artorias.obsidia.torture.fabric.client.datagen;

import dev.artorias.obsidia.core.client.datagen.CountedShapedRecipeBuilder;
import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Items;

import java.util.concurrent.CompletableFuture;

/**
 * Data generator provider of the mod's crafting recipes: the shackles, the key, the lockpick, the whip and the cage.
 */
public class ModRecipeProvider extends FabricRecipeProvider {
    /**
     * Creates the provider for the mod's crafting recipes.
     *
     * @param output           data output the recipes are written to
     * @param registriesFuture lookup of the game registries, resolved asynchronously by Fabric
     */
    public ModRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    /**
     * Generates the recipes and their recipe book unlock advancements. The shackles are two iron rings (a core
     * crafting part) joined by a chain in one row; the key is an iron ingot as the bow over two iron nuggets as the
     * shaft and the bit, in a column. Both come out empty, without a lock. The lockpick is an iron nugget as the pick
     * diagonally above a stick as the grip, the whip two ropes (a core crafting part) as the lash diagonally above a stick.
     * The cage is a counted recipe: a row of iron ingots as the roof, an iron door between two stacks of iron bars and a
     * row of planks as the floor; it comes out without a lock too.
     *
     * @param output receiver of the generated recipes and their advancements
     */
    @Override
    public void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.SHACKLES)
                .pattern("RCR")
                .define('R', CoreItems.IRON_RING)
                .define('C', Items.CHAIN)
                .unlockedBy(getHasName(CoreItems.IRON_RING), has(CoreItems.IRON_RING))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.KEY)
                .pattern("I")
                .pattern("N")
                .pattern("N")
                .define('I', Items.IRON_INGOT)
                .define('N', Items.IRON_NUGGET)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.LOCKPICK)
                .pattern(" N")
                .pattern("S ")
                .define('N', Items.IRON_NUGGET)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(Items.IRON_NUGGET), has(Items.IRON_NUGGET))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.WHIP)
                .pattern("  R")
                .pattern(" R ")
                .pattern("S  ")
                .define('R', CoreItems.ROPE)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(CoreItems.ROPE), has(CoreItems.ROPE))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModItems.CAGE)
                .pattern("III")
                .pattern("BDB")
                .pattern("PPP")
                .define('I', Items.IRON_INGOT)
                .define('B', Items.IRON_BARS, 4)
                .define('D', Items.IRON_DOOR)
                .define('P', ItemTags.PLANKS, 1)
                .unlockedBy(getHasName(Items.IRON_BARS), has(Items.IRON_BARS))
                .save(output);
    }
}
