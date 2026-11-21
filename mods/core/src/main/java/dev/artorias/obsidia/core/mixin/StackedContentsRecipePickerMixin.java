package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Common mixin into the recipe book matcher, which decides on both sides whether the inventory can craft a recipe and
 * how many times, and which items the recipe book places: a {@link CountedShapedRecipe} is matched with its expanded
 * ingredients, so each cell reserves as many items per craft as it requires, and the picked items are then reduced
 * back to one per cell for the placement.
 */
@Mixin(targets = "net.minecraft.world.entity.player.StackedContents$RecipePicker")
public abstract class StackedContentsRecipePickerMixin {
    @Shadow
    @Final
    private Recipe<?> recipe;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private StackedContentsRecipePickerMixin() {
    }

    /**
     * Gives the matcher the expanded ingredients of a counted recipe, both when it builds its ingredient list and when
     * it walks the ingredients to collect the picked items and give the reserved items back, so the two stay aligned.
     *
     * @param recipe   recipe being matched
     * @param original vanilla ingredient getter
     * @return the expanded ingredients of a counted recipe, the vanilla ones otherwise
     */
    @WrapOperation(
            method = {"<init>", "tryPick"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/Recipe;getIngredients()Lnet/minecraft/core/NonNullList;")
    )
    private NonNullList<Ingredient> obsidia$expandIngredients(Recipe<?> recipe,
                                                              Operation<NonNullList<Ingredient>> original) {
        if (recipe instanceof CountedShapedRecipe counted)
            return counted.getExpandedIngredients();

        return original.call(recipe);
    }

    /**
     * After a successful match, reduces the items picked for the expanded ingredients to one per cell, the layout the
     * recipe book placement walks.
     *
     * @param crafts number of crafts matched, unused
     * @param picks  receiver of the picked item ids, or {@code null} when only the result matters
     * @param info   callback info holding whether the match succeeded
     */
    @Inject(method = "tryPick", at = @At("RETURN"))
    private void obsidia$collapsePicks(int crafts, @Nullable IntList picks, CallbackInfoReturnable<Boolean> info) {
        if (picks != null && info.getReturnValueZ() && this.recipe instanceof CountedShapedRecipe counted)
            counted.collapsePicks(picks);
    }
}
