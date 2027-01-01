package dev.artorias.obsidia.core.neoforge.client.compat;

import dev.emi.emi.api.EmiEntrypoint;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiCraftingRecipe;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * EMI integration: shows every {@link CountedShapedRecipe} with its required counts. EMI lists it as a plain shaped
 * recipe on its own, with one item per cell, so that entry is replaced; the counts also make EMI's fill button move the
 * right number of items. Registered through its annotation, which is only read when EMI is installed, so
 * EMI stays an optional dependency.
 */
@EmiEntrypoint
public class EmiIntegration implements EmiPlugin {
    private static final int GRID_SIZE = 3;

    /**
     * Creates the integration. EMI instantiates it through its annotation.
     */
    public EmiIntegration() {
    }

    /**
     * Replaces EMI's own entry of every counted recipe with one whose inputs carry the required counts.
     *
     * @param registry EMI registry of the current reload
     */
    @Override
    public void register(EmiRegistry registry) {
        Set<ResourceLocation> ids = new HashSet<>();

        for (RecipeHolder<CraftingRecipe> holder : registry.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            if (holder.value() instanceof CountedShapedRecipe recipe) {
                ids.add(holder.id());
                registry.addRecipe(new CountedEmiRecipe(holder.id(), recipe));
            }
        }

        registry.removeRecipes(recipe -> !(recipe instanceof CountedEmiRecipe) && ids.contains(recipe.getId()));
    }

    /**
     * EMI crafting recipe built from a counted recipe: the pattern laid out in the 3x3 grid from the top left corner,
     * like EMI lays out shaped recipes, each cell with its required count.
     */
    private static final class CountedEmiRecipe extends EmiCraftingRecipe {
        /**
         * Creates the EMI recipe.
         *
         * @param id     recipe id
         * @param recipe counted recipe to show
         */
        private CountedEmiRecipe(ResourceLocation id, CountedShapedRecipe recipe) {
            super(inputs(recipe), EmiStack.of(recipe.getResultItem(Minecraft.getInstance().level.registryAccess())), id,
                    false);
        }

        /**
         * Lays the cells of the recipe out in the 3x3 grid, empty slots outside the pattern.
         *
         * @param recipe counted recipe to show
         * @return the nine grid inputs, row by row
         */
        private static List<EmiIngredient> inputs(CountedShapedRecipe recipe) {
            List<EmiIngredient> inputs = new ArrayList<>(GRID_SIZE * GRID_SIZE);

            for (int y = 0; y < GRID_SIZE; y++) {
                for (int x = 0; x < GRID_SIZE; x++) {
                    if (x < recipe.getWidth() && y < recipe.getHeight()) {
                        int cell = x + y * recipe.getWidth();

                        inputs.add(EmiIngredient.of(recipe.getIngredients().get(cell), Math.max(1, recipe.getCount(cell))));
                    } else {
                        inputs.add(EmiStack.EMPTY);
                    }
                }
            }

            return inputs;
        }
    }
}
