package dev.artorias.obsidia.furniture.registry;

import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.recipe.ClothDyeingRecipe;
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
     * Prevents instantiation; the class only holds the registered serializer.
     */
    private ModRecipeSerializers() {
    }

    /**
     * Loads the class, which registers the serializer. Called by {@code ObsidiaFurniture.init()}.
     */
    public static void init() {
    }
}
