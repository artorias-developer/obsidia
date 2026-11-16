package dev.artorias.obsidia.core.client.datagen;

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
     * Generates the recipes and their recipe book unlock advancements: wooden beams are cut from logs, iron rings
     * are bent from iron ingots.
     *
     * @param output receiver of the generated recipes and their advancements
     */
    @Override
    public void buildRecipes(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CoreItems.WOODEN_BEAM, 2)
                .pattern("L")
                .pattern("L")
                .pattern("L")
                .define('L', ItemTags.LOGS)
                .unlockedBy("has_log", has(ItemTags.LOGS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, CoreItems.IRON_RING, 2)
                .pattern(" I ")
                .pattern("I I")
                .pattern(" I ")
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);
    }
}
