package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.block.CrafterBlock;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Common mixin into the crafter block: crafting a {@link CountedShapedRecipe} removes the count each cell requires
 * instead of one item per slot, so the crafter costs the same as a crafting table.
 */
@Mixin(CrafterBlock.class)
public abstract class CrafterBlockMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private CrafterBlockMixin() {
    }

    /**
     * After vanilla has computed the remainders of the craft from the untouched grid, removes the extra items the
     * recipe requires in each slot; vanilla then dispenses the remainders and removes one item from every slot. The
     * remainder call is wrapped because it is the last point that has both the crafted recipe and the full grid.
     *
     * @param recipe   recipe the crafter has just crafted
     * @param input    grid contents the recipe was matched against
     * @param original vanilla remainder computation
     * @param crafter  block entity holding the grid
     * @return the remainders computed by vanilla
     */
    @WrapOperation(
            method = "dispenseFrom",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/crafting/CraftingRecipe;getRemainingItems(Lnet/minecraft/world/item/crafting/RecipeInput;)Lnet/minecraft/core/NonNullList;")
    )
    private NonNullList<ItemStack> obsidia$removeRequiredCounts(CraftingRecipe recipe, RecipeInput input,
                                                                 Operation<NonNullList<ItemStack>> original,
                                                                 @Local CrafterBlockEntity crafter) {
        NonNullList<ItemStack> remaining = original.call(recipe, input);
        int[] required = CountedShapedRecipe.requiredCountsBySlot(crafter, recipe);

        if (required != null) {
            for (int slot = 0; slot < required.length; slot++) {
                if (required[slot] > 1)
                    crafter.getItem(slot).shrink(required[slot] - 1);
            }
        }

        return remaining;
    }
}
