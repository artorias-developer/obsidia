package dev.artorias.obsidia.client.datagen;

import dev.artorias.obsidia.registry.ModItems;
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
 * Data generator provider of the mod's crafting recipes: the ballista, the ballista arrow and their intermediate parts.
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
	 * Generates the recipes and their recipe book unlock advancements. Beams and rings are intermediate parts:
	 * the ballista is assembled from them, a crossbow as the firing mechanism and string for the bow.
	 *
	 * @param output receiver of the generated recipes and their advancements
	 */
	@Override
	public void buildRecipes(RecipeOutput output) {
		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BALLISTA_ARROW, 3)
				.pattern(" I ")
				.pattern(" S ")
				.pattern("FSF")
				.define('I', Items.IRON_INGOT)
				.define('S', Items.STICK)
				.define('F', Items.FEATHER)
				.unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
				.save(output);

		ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.WOODEN_BEAM, 2)
				.pattern("L")
				.pattern("L")
				.pattern("L")
				.define('L', ItemTags.LOGS)
				.unlockedBy("has_log", has(ItemTags.LOGS))
				.save(output);

		ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.IRON_RING, 2)
				.pattern(" I ")
				.pattern("I I")
				.pattern(" I ")
				.define('I', Items.IRON_INGOT)
				.unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
				.save(output);

		ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BALLISTA)
				.pattern("SCS")
				.pattern("RBR")
				.pattern("B B")
				.define('S', Items.STRING)
				.define('C', Items.CROSSBOW)
				.define('R', ModItems.IRON_RING)
				.define('B', ModItems.WOODEN_BEAM)
				.unlockedBy(getHasName(ModItems.WOODEN_BEAM), has(ModItems.WOODEN_BEAM))
				.save(output);
	}
}
