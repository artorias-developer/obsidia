package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Common mixin into the server side of the recipe book, which moves items from the inventory into the crafting grid
 * when a player clicks a recipe: for a {@link CountedShapedRecipe} every cell gets its required count per craft, the
 * number of crafts is limited so each cell fits in one stack, and items already in the grid are counted in crafts
 * rather than items when vanilla decides how many crafts to add.
 */
@Mixin(ServerPlaceRecipe.class)
public abstract class ServerPlaceRecipeMixin {
    /**
     * Menu whose crafting grid the recipe book fills.
     */
    @Shadow
    protected RecipeBookMenu<?, ?> menu;

    @Unique
    @Nullable
    private CountedShapedRecipe obsidia$recipe;

    @Unique
    private int obsidia$nextCell;

    @Unique
    private final Map<ItemStack, Integer> obsidia$gridCounts = new IdentityHashMap<>();

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerPlaceRecipeMixin() {
    }

    /**
     * Before vanilla handles a clicked counted recipe, remembers it and the count the recipe takes from each grid
     * stack it already matches, so that the stack sizes vanilla compares become numbers of crafts.
     *
     * @param holder  clicked recipe
     * @param maximum whether the player asked for as many crafts as possible, unused
     * @param info    callback info, unused
     */
    @Inject(method = "handleRecipeClicked", at = @At("HEAD"))
    private void obsidia$startPlacing(RecipeHolder<?> holder, boolean maximum, CallbackInfo info) {
        this.obsidia$gridCounts.clear();
        this.obsidia$nextCell = 0;
        this.obsidia$recipe = holder.value() instanceof CountedShapedRecipe counted ? counted : null;

        if (this.obsidia$recipe == null)
            return;

        CraftingContainer grid = null;
        int[] required = null;

        for (int index = 0; index <= this.menu.getGridWidth() * this.menu.getGridHeight(); index++) {
            if (index == this.menu.getResultSlotIndex())
                continue;

            Slot slot = this.menu.getSlot(index);

            if (!(slot.container instanceof CraftingContainer container))
                continue;

            if (container != grid) {
                grid = container;
                required = CountedShapedRecipe.requiredCountsBySlot(container, this.obsidia$recipe);
            }

            if (required != null && slot.getContainerSlot() < required.length && required[slot.getContainerSlot()] > 1)
                this.obsidia$gridCounts.put(slot.getItem(), required[slot.getContainerSlot()]);
        }
    }

    /**
     * Forgets the clicked recipe once vanilla is done with it, so other placements (furnaces) stay vanilla.
     *
     * @param holder  clicked recipe, unused
     * @param maximum whether the player asked for as many crafts as possible, unused
     * @param info    callback info, unused
     */
    @Inject(method = "handleRecipeClicked", at = @At("RETURN"))
    private void obsidia$finishPlacing(RecipeHolder<?> holder, boolean maximum, CallbackInfo info) {
        this.obsidia$recipe = null;
        this.obsidia$gridCounts.clear();
    }

    /**
     * Reports a grid stack of a counted cell as the number of crafts it holds, where vanilla compares grid stack sizes
     * with numbers of crafts (whether more crafts fit, how many crafts the grid already holds). For every other recipe
     * no grid stack is counted, so the count is returned at once without a lookup.
     *
     * @param stack    grid stack
     * @param original vanilla count getter
     * @return the number of crafts in a counted cell, the stack size otherwise
     */
    @WrapOperation(
            method = {"handleRecipeClicked", "getStackSize"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/ItemStack;getCount()I")
    )
    private int obsidia$countCrafts(ItemStack stack, Operation<Integer> original) {
        int count = original.call(stack);

        if (this.obsidia$gridCounts.isEmpty())
            return count;

        Integer required = this.obsidia$gridCounts.get(stack);

        return required == null ? count : count / required;
    }

    /**
     * Limits the number of crafts to place so that every counted cell fits in one stack of the picked item; vanilla
     * only limits it by the stack size, assuming one item per craft.
     *
     * @param crafts number of crafts vanilla is about to place
     * @param picks  item id picked for every cell
     * @return the number of crafts to place
     */
    @ModifyVariable(
            method = "handleRecipeClicked",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/StackedContents;canCraft(Lnet/minecraft/world/item/crafting/Recipe;Lit/unimi/dsi/fastutil/ints/IntList;I)Z", ordinal = 1),
            index = 5
    )
    private int obsidia$limitCrafts(int crafts, @Local IntList picks) {
        CountedShapedRecipe recipe = this.obsidia$recipe;

        if (recipe == null || picks.size() != recipe.getIngredients().size())
            return crafts;

        int limited = crafts;

        for (int cell = 0; cell < picks.size(); cell++) {
            int required = recipe.getCount(cell);

            if (required > 1 && picks.getInt(cell) != 0)
                limited = Math.min(limited, StackedContents.fromStackingIndex(picks.getInt(cell)).getMaxStackSize() / required);
        }

        return limited;
    }

    /**
     * Moves the required count per craft into each cell; vanilla calls this once per pattern cell in pattern order and
     * moves one item per craft.
     *
     * @param amount number of items vanilla moves into the cell, one per craft
     * @return the number of items to move
     */
    @ModifyVariable(method = "addItemToSlot(Ljava/lang/Integer;IIII)V", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private int obsidia$moveRequiredCount(int amount) {
        CountedShapedRecipe recipe = this.obsidia$recipe;

        if (recipe == null || this.obsidia$nextCell >= recipe.getIngredients().size())
            return amount;

        return amount * Math.max(1, recipe.getCount(this.obsidia$nextCell++));
    }
}
