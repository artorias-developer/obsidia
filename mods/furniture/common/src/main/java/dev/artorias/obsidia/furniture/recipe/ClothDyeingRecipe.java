package dev.artorias.obsidia.furniture.recipe;

import dev.artorias.obsidia.furniture.item.TableClothItem;
import dev.artorias.obsidia.furniture.registry.ModRecipeSerializers;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Crafting of a cloth and a dye of another colour into the cloth in that colour.
 */
public class ClothDyeingRecipe extends CustomRecipe {
    /**
     * Creates the recipe.
     *
     * @param id       id of the recipe
     * @param category category of the recipe book
     */
    public ClothDyeingRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    /**
     * Tells whether the grid holds only a cloth and a dye of another colour.
     *
     * @param input the grid
     * @param level unused
     * @return {@code true} if it does
     */
    @Override
    public boolean matches(CraftingContainer input, Level level) {
        return !dye(input).isEmpty();
    }

    /**
     * Creates the dyed cloth.
     *
     * @param input      the grid
     * @param registries unused
     * @return the cloth
     */
    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        return dye(input);
    }

    /**
     * Dyes the cloth of a grid.
     *
     * @param input the grid
     * @return the dyed cloth, empty without a cloth or a dye of another colour
     */
    private static ItemStack dye(CraftingContainer input) {
        ItemStack cloth = ItemStack.EMPTY;
        DyeItem dye = null;
        int count = 0;

        for (ItemStack stack : input.getItems()) {
            if (!stack.isEmpty())
                count++;
            if (stack.getItem() instanceof TableClothItem)
                cloth = stack;
            else if (stack.getItem() instanceof DyeItem item)
                dye = item;
        }

        if (count != 2 || cloth.isEmpty() || dye == null || TableClothItem.getColor(cloth) == dye.getDyeColor())
            return ItemStack.EMPTY;

        ItemStack dyed = cloth.copyWithCount(1);

        TableClothItem.setColor(dyed, dye.getDyeColor());
        return dyed;
    }

    /**
     * Tells whether the recipe fits a grid.
     *
     * @param width  width of the grid
     * @param height height of the grid
     * @return {@code true} for two slots and more
     */
    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    /**
     * Returns the serializer of the recipe.
     *
     * @return the serializer
     */
    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.CLOTH_DYEING;
    }
}
