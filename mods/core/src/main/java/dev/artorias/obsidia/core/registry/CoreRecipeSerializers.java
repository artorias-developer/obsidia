package dev.artorias.obsidia.core.registry;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Registry of the core recipe serializers: recipe types shared by the recipes of several Obsidia mods.
 */
public final class CoreRecipeSerializers {
    /**
     * Shaped crafting recipe whose cells may require several items ({@code obsidia_core:crafting_shaped_counted}).
     */
    public static final RecipeSerializer<CountedShapedRecipe> CRAFTING_SHAPED_COUNTED =
            ObsidiaCore.REGISTRAR.register(BuiltInRegistries.RECIPE_SERIALIZER, "crafting_shaped_counted",
                    new CountedShapedRecipe.Serializer());

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private CoreRecipeSerializers() {
    }

    /**
     * Forces class loading, which registers the serializers.
     */
    public static void init() {
    }
}
