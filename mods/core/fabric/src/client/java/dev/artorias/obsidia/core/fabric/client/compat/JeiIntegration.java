package dev.artorias.obsidia.core.fabric.client.compat;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.ICraftingGridHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.extensions.vanilla.crafting.ICraftingCategoryExtension;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * JEI integration: shows every {@link CountedShapedRecipe} in the crafting category with its required counts. JEI
 * picks the extension registered for the exact recipe class over its generic crafting one; the counts also make JEI's
 * transfer button move the right number of items. Registered through the {@code jei_mod_plugin} entrypoint, which is
 * only read when JEI is installed, so JEI stays an optional dependency.
 */
public class JeiIntegration implements IModPlugin {
    private static final ResourceLocation UID = ObsidiaCore.REGISTRAR.id("jei_plugin");

    /**
     * Creates the integration. JEI instantiates it through the {@code jei_mod_plugin} entrypoint.
     */
    public JeiIntegration() {
    }

    /**
     * Returns the unique id of the plugin.
     *
     * @return {@code obsidia_core:jei_plugin}
     */
    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    /**
     * Registers the counted recipe extension of the crafting category.
     *
     * @param registration JEI registration of vanilla category extensions
     */
    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        registration.getCraftingCategory().addCategoryExtension(CountedShapedRecipe.class, CountedExtension::new);
    }

    /**
     * Crafting category extension of one counted recipe, laying it out like a shaped one, each cell showing its
     * accepted items in the required count.
     */
    private static final class CountedExtension implements ICraftingCategoryExtension {
        private final CountedShapedRecipe recipe;

        /**
         * Creates the extension of a recipe.
         *
         * @param recipe recipe to show
         */
        private CountedExtension(CountedShapedRecipe recipe) {
            this.recipe = recipe;
        }

        /**
         * Sets the result and the grid inputs of the recipe.
         *
         * @param builder    layout builder of the recipe
         * @param gridHelper JEI helper placing the inputs in the crafting grid
         * @param focuses    current focuses, unused
         */
        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ICraftingGridHelper gridHelper, IFocusGroup focuses) {
            CountedShapedRecipe recipe = this.recipe;
            List<List<ItemStack>> inputs = new ArrayList<>(recipe.getIngredients().size());

            for (int cell = 0; cell < recipe.getIngredients().size(); cell++) {
                int count = Math.max(1, recipe.getCount(cell));

                inputs.add(Arrays.stream(recipe.getIngredients().get(cell).getItems())
                        .map(stack -> stack.copyWithCount(count))
                        .toList());
            }

            gridHelper.createAndSetOutputs(builder,
                    List.of(recipe.getResultItem(Minecraft.getInstance().level.registryAccess())));
            gridHelper.createAndSetInputs(builder, new ArrayList<>(inputs), recipe.getWidth(), recipe.getHeight());
        }

        /**
         * Returns the recipe id, shown on the result tooltip with advanced tooltips.
         *
         * @return the id of the recipe
         */
        @Override
        public ResourceLocation getRegistryName() {
            return this.recipe.getId();
        }

        /**
         * Returns the pattern width.
         *
         * @return the width of the pattern
         */
        @Override
        public int getWidth() {
            return this.recipe.getWidth();
        }

        /**
         * Returns the pattern height.
         *
         * @return the height of the pattern
         */
        @Override
        public int getHeight() {
            return this.recipe.getHeight();
        }
    }
}
