package dev.artorias.obsidia.core.client.mixin;

import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.recipebook.GhostRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * Client mixin into the ghost recipe the recipe book shows in the crafting grid when the player lacks items: draws the
 * required count on every cell of a {@link CountedShapedRecipe} that needs more than one item, like a stack size.
 */
@Mixin(GhostRecipe.class)
public abstract class GhostRecipeMixin {
    @Unique
    private static final int OBSIDIA$CACHED_COUNTS = 64;

    @Unique
    private static final String[] OBSIDIA$COUNT_TEXTS = obsidia$buildCountTexts();

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GhostRecipeMixin() {
    }

    /**
     * Returns the shown recipe.
     *
     * @return the recipe, or {@code null} when nothing is shown
     */
    @Shadow
    @Nullable
    public abstract RecipeHolder<?> getRecipe();

    /**
     * Returns a shown ingredient.
     *
     * @param index index of the ingredient, 0 being the result
     * @return the ghost ingredient
     */
    @Shadow
    public abstract GhostRecipe.GhostIngredient get(int index);

    /**
     * Returns the number of shown ingredients.
     *
     * @return the number of ghost ingredients, the result included
     */
    @Shadow
    public abstract int size();

    /**
     * After the ghost items are drawn, draws the count of every counted cell over its item. The recipe book adds the
     * result first, then one ghost ingredient per non-empty cell in pattern order, which maps each ghost ingredient
     * back to its cell.
     *
     * @param graphics  GUI graphics the ghost recipe is drawn with
     * @param minecraft client instance
     * @param left      left edge of the container screen
     * @param top       top edge of the container screen
     * @param large     whether the result slot is large, unused
     * @param delta     partial tick, unused
     * @param info      callback info, unused
     */
    @Inject(method = "render", at = @At("RETURN"))
    private void obsidia$renderCounts(GuiGraphics graphics, Minecraft minecraft, int left, int top, boolean large,
                                      float delta, CallbackInfo info) {
        RecipeHolder<?> holder = getRecipe();

        if (holder == null || !(holder.value() instanceof CountedShapedRecipe recipe))
            return;

        List<Ingredient> ingredients = recipe.getIngredients();
        int ghost = 1;

        for (int cell = 0; cell < ingredients.size() && ghost < size(); cell++) {
            if (ingredients.get(cell).isEmpty())
                continue;

            GhostRecipe.GhostIngredient ingredient = get(ghost++);
            int count = recipe.getCount(cell);

            if (count > 1)
                graphics.renderItemDecorations(minecraft.font, ingredient.getItem(), ingredient.getX() + left,
                        ingredient.getY() + top, obsidia$countText(count));
        }
    }

    /**
     * Builds the texts of the counts a cell usually requires, so drawing them every frame builds no strings.
     *
     * @return the texts of the counts 0 to 64, indexed by count
     */
    @Unique
    private static String[] obsidia$buildCountTexts() {
        String[] texts = new String[OBSIDIA$CACHED_COUNTS + 1];

        for (int count = 0; count < texts.length; count++) {
            texts[count] = Integer.toString(count);
        }

        return texts;
    }

    /**
     * Returns the text drawn for a cell count.
     *
     * @param count required count of a cell
     * @return the cached text for counts up to 64, otherwise a new one
     */
    @Unique
    private static String obsidia$countText(int count) {
        return count <= OBSIDIA$CACHED_COUNTS ? OBSIDIA$COUNT_TEXTS[count] : Integer.toString(count);
    }
}
