package dev.artorias.obsidia.furniture.recipe;

import com.google.gson.JsonObject;
import dev.artorias.obsidia.furniture.item.TableClothItem;
import dev.artorias.obsidia.furniture.registry.ModRecipeSerializers;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;

/**
 * Shaped recipe of a cloth in one colour. Vanilla recipes cannot have a result with a tag, so the recipe file names the colour besides
 * the vanilla fields.
 */
public class ColoredClothRecipe extends ShapedRecipe {
    /**
     * Name of the field with the colour in the recipe file.
     */
    public static final String COLOR_KEY = "color";

    /**
     * Creates the recipe.
     *
     * @param recipe the vanilla recipe it is made from
     * @param result the cloth in its colour
     */
    private ColoredClothRecipe(ShapedRecipe recipe, ItemStack result) {
        super(recipe.getId(), recipe.getGroup(), recipe.category(), recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), result,
                recipe.showNotification());
    }

    /**
     * Returns the serializer of the recipe.
     *
     * @return the serializer
     */
    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.COLORED_CLOTH;
    }

    /**
     * Reads and writes the recipe with the vanilla serializer of shaped recipes.
     */
    public static class Serializer implements RecipeSerializer<ColoredClothRecipe> {
        /**
         * Creates the serializer.
         */
        public Serializer() {
        }

        /**
         * Reads a recipe file.
         *
         * @param id   id of the recipe
         * @param json contents of the file
         * @return the recipe
         */
        @Override
        public ColoredClothRecipe fromJson(ResourceLocation id, JsonObject json) {
            ShapedRecipe recipe = SHAPED_RECIPE.fromJson(id, json);
            ItemStack result = recipe.getResultItem(RegistryAccess.EMPTY).copy();

            TableClothItem.setColor(result, DyeColor.byName(GsonHelper.getAsString(json, COLOR_KEY), DyeColor.WHITE));
            return new ColoredClothRecipe(recipe, result);
        }

        /**
         * Reads a recipe sent by the server; its result has the colour already.
         *
         * @param id     id of the recipe
         * @param buffer received data
         * @return the recipe
         */
        @Override
        public ColoredClothRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buffer) {
            ShapedRecipe recipe = SHAPED_RECIPE.fromNetwork(id, buffer);

            return new ColoredClothRecipe(recipe, recipe.getResultItem(RegistryAccess.EMPTY));
        }

        /**
         * Writes a recipe for the client.
         *
         * @param buffer data to write to
         * @param recipe the recipe
         */
        @Override
        public void toNetwork(FriendlyByteBuf buffer, ColoredClothRecipe recipe) {
            SHAPED_RECIPE.toNetwork(buffer, recipe);
        }
    }
}
