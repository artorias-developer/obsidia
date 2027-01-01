package dev.artorias.obsidia.furniture.fabric.client.datagen;

import com.google.gson.JsonObject;
import dev.artorias.obsidia.core.registry.CoreItems;
import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.TableCover;
import dev.artorias.obsidia.furniture.item.TableClothItem;
import dev.artorias.obsidia.furniture.recipe.ColoredClothRecipe;
import dev.artorias.obsidia.furniture.registry.ModBlocks;
import dev.artorias.obsidia.furniture.registry.ModItems;
import dev.artorias.obsidia.furniture.registry.ModRecipeSerializers;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.datagen.v1.FabricDataOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.FinishedRecipe;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SpecialRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;

/**
 * Data generator provider of the crafting recipes.
 */
public class ModRecipeProvider extends FabricRecipeProvider {
    /**
     * Creates the provider.
     *
     * @param output data output the recipes are written to
     */
    public ModRecipeProvider(FabricDataOutput output) {
        super(output);
    }

    /**
     * Generates the recipes from planks of the tree ({@code P}) and wooden beams ({@code B}), those of the cloths from wool ({@code W})
     * and string ({@code S}), which is laid differently for each design.
     *
     * @param output receiver of the recipes and their advancements
     */
    @Override
    public void buildRecipes(Consumer<FinishedRecipe> output) {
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
        SpecialRecipeBuilder.special(ModRecipeSerializers.CLOTH_DYEING).save(output, ObsidiaFurniture.REGISTRAR.id("cloth_dyeing").toString());
    }

    /**
     * Generates the recipes of a cloth, one per colour of the wool, shown as one in the recipe book.
     *
     * @param output receiver of the recipes and their advancements
     * @param cover  the crafted cloth
     * @param rows   rows of the pattern
     */
    private static void saveCloth(Consumer<FinishedRecipe> output, TableCover cover, String... rows) {
        TableClothItem cloth = ModItems.CLOTHS.get(cover);
        boolean thread = String.join("", rows).contains("S");

        for (DyeColor color : DyeColor.values()) {
            Item wool = BuiltInRegistries.ITEM.get(new ResourceLocation(color.getName() + "_wool"));
            ShapedRecipeBuilder recipe = ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, cloth).group(cover.getSerializedName()).define('W', wool);

            for (String row : rows) {
                recipe.pattern(row);
            }

            if (thread)
                recipe.define('S', Items.STRING);

            recipe.unlockedBy(getHasName(wool), has(wool)).save(finished -> output.accept(new ColoredRecipe(finished, color)),
                    ObsidiaFurniture.REGISTRAR.id(color.getName() + "_" + cover.getSerializedName()));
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
    private static void save(Consumer<FinishedRecipe> output, Block block, Block planks, String... rows) {
        ShapedRecipeBuilder recipe = ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, block);

        for (String row : rows) {
            recipe.pattern(row);
        }

        recipe.define('P', planks).define('B', CoreItems.WOODEN_BEAM).unlockedBy(getHasName(planks), has(planks)).save(output);
    }

    /**
     * Shaped recipe of a cloth with its colour.
     *
     * @param recipe the vanilla recipe
     * @param color  colour of the cloth
     */
    private record ColoredRecipe(FinishedRecipe recipe, DyeColor color) implements FinishedRecipe {
        /**
         * Writes the vanilla fields and the colour.
         *
         * @param json recipe JSON to write into
         */
        @Override
        public void serializeRecipeData(JsonObject json) {
            this.recipe.serializeRecipeData(json);
            json.addProperty(ColoredClothRecipe.COLOR_KEY, this.color.getName());
        }

        /**
         * Returns the recipe id.
         *
         * @return the id
         */
        @Override
        public ResourceLocation getId() {
            return this.recipe.getId();
        }

        /**
         * Returns the serializer written as the recipe type.
         *
         * @return the serializer of coloured cloths
         */
        @Override
        public RecipeSerializer<?> getType() {
            return ModRecipeSerializers.COLORED_CLOTH;
        }

        /**
         * Writes the unlock advancement.
         *
         * @return the advancement JSON
         */
        @Override
        public JsonObject serializeAdvancement() {
            return this.recipe.serializeAdvancement();
        }

        /**
         * Returns the id of the unlock advancement.
         *
         * @return the id
         */
        @Override
        public ResourceLocation getAdvancementId() {
            return this.recipe.getAdvancementId();
        }
    }
}
