package dev.artorias.obsidia.core.mixin;

import dev.artorias.obsidia.core.recipe.CountedShapedRecipe;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.RecipeCraftingHolder;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common mixin into the crafting result slot (player inventory and crafting table): taking the result of a
 * {@link CountedShapedRecipe} removes the count each cell requires instead of one item per slot.
 */
@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    @Shadow
    @Final
    private CraftingContainer craftSlots;

    @Unique
    private int @Nullable [] obsidia$requiredCounts;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ResultSlotMixin() {
    }

    /**
     * Before the ingredients are removed, works out how many items each grid slot gives up. The server takes the
     * recipe the result container remembers from the last grid change; the client, which predicts the take, looks it
     * up like vanilla does for the remaining items.
     *
     * @param player player taking the result
     * @param stack  taken result, unused
     * @param info   callback info, unused
     */
    @Inject(method = "onTake", at = @At("HEAD"))
    private void obsidia$findRequiredCounts(Player player, ItemStack stack, CallbackInfo info) {
        Recipe<?> recipe;

        if (((Slot) (Object) this).container instanceof RecipeCraftingHolder holder && holder.getRecipeUsed() != null)
            recipe = holder.getRecipeUsed().value();
        else
            recipe = player.level().getRecipeManager()
                    .getRecipeFor(RecipeType.CRAFTING, this.craftSlots.asCraftInput(), player.level())
                    .map(RecipeHolder::value)
                    .orElse(null);

        this.obsidia$requiredCounts = CountedShapedRecipe.requiredCountsBySlot(this.craftSlots, recipe);
    }

    /**
     * Replaces the single item vanilla removes from a grid slot with the count the recipe requires there.
     *
     * @param slot  index of the grid slot
     * @param count number of items vanilla removes, 1
     * @return the number of items to remove
     */
    @ModifyArg(
            method = "onTake",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/inventory/CraftingContainer;removeItem(II)Lnet/minecraft/world/item/ItemStack;"),
            index = 1
    )
    private int obsidia$removeRequiredCount(int slot, int count) {
        int[] required = this.obsidia$requiredCounts;

        return required != null && required[slot] > count ? required[slot] : count;
    }
}
