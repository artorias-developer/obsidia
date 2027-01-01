package dev.artorias.obsidia.furniture.fabric.client.datagen;

import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.TableCover;
import dev.artorias.obsidia.furniture.item.TableClothItem;
import dev.artorias.obsidia.furniture.recipe.ClothDyeingRecipe;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModItems;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementRequirements;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.critereon.RecipeUnlockedTrigger;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.block.Block;

/**
 * Data generator provider of the crafting recipes.
 */
public class ModRecipeProvider extends FabricRecipeProvider {
    /**
     * Creates the provider.
     *
     * @param output           data output the recipes are written to
     * @param registriesFuture lookup of the game registries
     */
    public ModRecipeProvider(FabricDataOutput output, CompletableFuture<HolderLookup.Provider> registriesFuture) {
        super(output, registriesFuture);
    }

    /**
     * Generates the recipes from planks of the tree ({@code P}) and wooden beams ({@code B}), those of the cloths from wool ({@code W})
     * and string ({@code S}), which is laid differently for each design.
     *
     * @param output receiver of the recipes and their advancements
     */
    @Override
    public void buildRecipes(RecipeOutput output) {
        ModBlocks.ARMCHAIRS.forEach((type, block) -> save(output, block, type.getPlanks(), "P  ", "PPP", "B B"));
        ModBlocks.CHAIRS.forEach((type, block) -> save(output, block, type.getPlanks(), "P ", "PP", "BB"));
        ModBlocks.STOOLS.forEach((wood, block) -> save(output, block, wood.getPlanks(), "P", "B"));
        ModBlocks.BENCHES.forEach((wood, block) -> save(output, block, wood.getPlanks(), "PP", "BB"));
        ModBlocks.TABLES.forEach((wood, block) -> save(output, block, wood.getPlanks(), "PPP", "B B"));
        ModBlocks.FEAST_TABLES.forEach((wood, block) -> save(output, block, wood.getPlanks(), "PPP", "PPP", "B B"));
        saveCloth(output, TableCover.RUNNER_PLAIN, "W", "W");
        saveCloth(output, TableCover.RUNNER_BORDER, "SWS", "SWS");
        saveCloth(output, TableCover.RUNNER_WREATH, "WSW");
        saveCloth(output, TableCover.RUNNER_POMEGRANATE, "WS", "SW");
        saveCloth(output, TableCover.RUNNER_ARABESQUE, " W ", "S S", " W ");
        saveCloth(output, TableCover.RUNNER_SUN, "W", "S", "W");
        saveCloth(output, TableCover.TABLECLOTH_PLAIN, "WW", "WW");
        saveCloth(output, TableCover.TABLECLOTH_BORDER, "SWS", "W W", "SWS");
        saveCloth(output, TableCover.TABLECLOTH_WREATH, "WSW", "WSW");
        saveCloth(output, TableCover.TABLECLOTH_POMEGRANATE, "WSW", "S S", "WSW");
        saveCloth(output, TableCover.TABLECLOTH_ARABESQUE, " W ", "WSW", " W ");
        saveCloth(output, TableCover.TABLECLOTH_SUN, "W W", " S ", "W W");
        SpecialRecipeBuilder.special(ClothDyeingRecipe::new).save(output, ObsidiaFurniture.REGISTRAR.id("cloth_dyeing").toString());
    }

    /**
     * Generates the recipes of a cloth, one per colour of the wool, shown as one in the recipe book.
     *
     * @param output receiver of the recipes and their advancements
     * @param cover  the crafted cloth
     * @param rows   rows of the pattern
     */
    private static void saveCloth(RecipeOutput output, TableCover cover, String... rows) {
        TableClothItem cloth = ModItems.CLOTHS.get(cover);
        boolean thread = String.join("", rows).contains("S");

        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(ResourceLocation.withDefaultNamespace(color.getName() + "_wool"));
            Map<Character, Ingredient> key = new HashMap<>(Map.of('W', Ingredient.of(wool)));

            if (thread)
                key.put('S', Ingredient.of(Items.STRING));

            ResourceLocation id = ObsidiaFurniture.REGISTRAR.id(color.getName() + "_" + cover.getSerializedName());
            Advancement.Builder advancement = output.advancement()
                    .addCriterion("has_the_recipe", RecipeUnlockedTrigger.unlocked(id))
                    .addCriterion(getHasName(wool), has(wool))
                    .rewards(AdvancementRewards.Builder.recipe(id))
                    .requirements(AdvancementRequirements.Strategy.OR);

            output.accept(id, new ShapedRecipe(cover.getSerializedName(), CraftingBookCategory.MISC, ShapedRecipePattern.of(key, rows), cloth.create(color)),
                    advancement.build(id.withPrefix("recipes/" + RecipeCategory.DECORATIONS.getFolderName() + "/")));
        }
    }

    /**
     * Generates a recipe.
     *
     * @param output receiver of the recipe and its advancement
     * @param block  the crafted piece
     * @param planks planks of its tree
     * @param rows   rows of the pattern
     */
    private static void save(RecipeOutput output, Block block, Block planks, String... rows) {
        ShapedRecipeBuilder recipe = ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, block);

        for (String row : rows) {
            recipe.pattern(row);
        }

        recipe.define('P', planks).define('B', CoreItems.WOODEN_BEAM).unlockedBy(getHasName(planks), has(planks)).save(output);
    }
}
