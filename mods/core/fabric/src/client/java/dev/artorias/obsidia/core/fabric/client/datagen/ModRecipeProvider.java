package dev.artorias.obsidia.core.fabric.client.datagen;

import dev.artorias.obsidia.core.registry.CoreItems;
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
 * Data generator provider of the core crafting recipes: the crafting parts shared by Obsidia mods.
 */
public class ModRecipeProvider extends FabricRecipeProvider {
    /**
     * Creates the provider for the core crafting recipes.
     *
     * @param output           data output the recipes are written to
     * @param registriesFuture lookup of the game registries, resolved asynchronously by Fabric
     */
    public ModRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    /**
     * Generates the recipes and their recipe book unlock advancements: wooden beams are cut from planks, iron rings
     * are bent from iron ingots, wheels are four wooden beams around an iron nugget,
     * ropes are twisted from three strings.
     *
     * @param output receiver of the generated recipes and their advancements
     */
    @Override
    public void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CoreItems.WOODEN_BEAM)
                .pattern("L")
                .pattern("L")
                .pattern("L")
                .define('L', ItemTags.PLANKS)
                .unlockedBy("has_planks", has(ItemTags.PLANKS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CoreItems.IRON_RING, 2)
                .pattern(" I ")
                .pattern("I I")
                .pattern(" I ")
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CoreItems.WHEEL)
                .pattern(" B ")
                .pattern("BRB")
                .pattern(" B ")
                .define('B', CoreItems.WOODEN_BEAM)
                .define('R', Items.IRON_NUGGET)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CoreItems.ROPE)
                .pattern("S")
                .pattern("S")
                .pattern("S")
                .define('S', Items.STRING)
                .unlockedBy(getHasName(Items.STRING), has(Items.STRING))
                .save(output);
    }
}
