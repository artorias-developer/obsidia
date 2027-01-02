package dev.artorias.obsidia.core.client.guide;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;

/**
 * One entry of a gallery: an item whose model is shown large, with its recipe.
 *
 * @param stack  the item
 * @param recipe id of its recipe
 */
public record GuideEntry(ItemStack stack, ResourceLocation recipe) {
    /**
     * Creates the entry of an item whose recipe has the id of the item.
     *
     * @param item the item
     * @return the entry
     */
    public static GuideEntry of(ItemLike item) {
        return new GuideEntry(new ItemStack(item), BuiltInRegistries.ITEM.getKey(item.asItem()));
    }
}
