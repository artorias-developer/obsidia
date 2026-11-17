package dev.artorias.obsidia.siege.client.datagen;

import dev.artorias.obsidia.core.client.datagen.CountedShapedRecipeBuilder;
import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.siege.registry.ModItems;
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
 * Data generator provider of the mod's crafting recipes: the siege weapons, their ammo and the repair hammer.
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
     * Generates the recipes and their recipe book unlock advancements. Beams and rings are the core crafting parts:
     * the ballista is assembled from them, string for the bow and a tripwire hook as the trigger, its base taking
     * stacks of rings and beams (a counted recipe); the cannon from them with iron blocks as the barrel and a flint and
     * steel to light the charge; the catapult from them with string for the torsion skein, its frame taking stacks of
     * beams (a counted recipe). Cannon balls are cast from iron, catapult boulders hewn from four cobblestone-like
     * blocks. The repair hammer is an iron head with an iron ring around a stick handle.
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

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.BALLISTA)
                .pattern("BBB")
                .pattern("STS")
                .pattern("RWR")
                .define('B', CoreItems.WOODEN_BEAM)
                .define('S', Items.STRING)
                .define('T', Items.TRIPWIRE_HOOK)
                .define('R', CoreItems.IRON_RING, 2)
                .define('W', CoreItems.WOODEN_BEAM, 4)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CANNON)
                .pattern("III")
                .pattern("RFR")
                .pattern("B B")
                .define('I', Items.IRON_BLOCK)
                .define('R', CoreItems.IRON_RING)
                .define('F', Items.FLINT_AND_STEEL)
                .define('B', CoreItems.WOODEN_BEAM)
                .unlockedBy(getHasName(CoreItems.IRON_RING), has(CoreItems.IRON_RING))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CANNON_BALL, 2)
                .pattern("II")
                .pattern("II")
                .define('I', Items.IRON_INGOT)
                .unlockedBy(getHasName(Items.IRON_INGOT), has(Items.IRON_INGOT))
                .save(output);

        CountedShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT)
                .pattern(" B ")
                .pattern("SRS")
                .pattern("WBW")
                .define('B', CoreItems.WOODEN_BEAM)
                .define('S', Items.STRING)
                .define('R', CoreItems.IRON_RING)
                .define('W', CoreItems.WOODEN_BEAM, 4)
                .unlockedBy(getHasName(CoreItems.WOODEN_BEAM), has(CoreItems.WOODEN_BEAM))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.CATAPULT_BOULDER)
                .pattern("CC")
                .pattern("CC")
                .define('C', ItemTags.STONE_CRAFTING_MATERIALS)
                .unlockedBy("has_stone_crafting_material", has(ItemTags.STONE_CRAFTING_MATERIALS))
                .save(output);

        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.REPAIR_HAMMER)
                .pattern("IRI")
                .pattern(" S ")
                .pattern(" S ")
                .define('I', Items.IRON_INGOT)
                .define('R', CoreItems.IRON_RING)
                .define('S', Items.STICK)
                .unlockedBy(getHasName(CoreItems.IRON_RING), has(CoreItems.IRON_RING))
                .save(output);
    }
}
