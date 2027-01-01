package dev.artorias.obsidia.furniture.registry;

import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.recipe.ClothDyeingRecipe;
import dev.artorias.obsidia.furniture.recipe.ColoredClothRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;

/**
 * Registry of the mod's recipe serializers.
 */
public final class ModRecipeSerializers {
    /**
     * Dyeing of a cloth in the crafting grid ({@code obsidia_furniture:crafting_special_clothdyeing}).
     */
    public static final RecipeSerializer<ClothDyeingRecipe> CLOTH_DYEING = ObsidiaFurniture.REGISTRAR.register(
            BuiltInRegistries.RECIPE_SERIALIZER, "crafting_special_clothdyeing", new SimpleCraftingRecipeSerializer<>(ClothDyeingRecipe::new));

    /**
     * Shaped recipe of a cloth in one colour ({@code obsidia_furniture:crafting_shaped_cloth}).
     */
    public static final RecipeSerializer<ColoredClothRecipe> COLORED_CLOTH = ObsidiaFurniture.REGISTRAR.register(
            BuiltInRegistries.RECIPE_SERIALIZER, "crafting_shaped_cloth", new ColoredClothRecipe.Serializer());

    /**
     * Prevents instantiation; the class only holds the registered serializers.
     */
    private ModRecipeSerializers() {
    }

    /**
     * Loads the class, which registers the serializers. Called by {@code ObsidiaFurniture.init()}.
     */
    public static void init() {
    }
}
