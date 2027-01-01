package dev.artorias.obsidia.core.api;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Items that come in several variants told apart by their components, such as the colours of a piece of furniture. The
 * Obsidia tab shows such an item in one slot whose variants change every second; a right click on it opens all of them to
 * choose from.
 */
public final class ItemVariants {
    private static final Map<Item, Supplier<List<ItemStack>>> VARIANTS = new HashMap<>();
    private static final Map<Item, List<ItemStack>> CREATED = new HashMap<>();

    /**
     * Prevents instantiation; the class only holds the variants.
     */
    private ItemVariants() {
    }

    /**
     * Registers the variants of an item.
     *
     * @param item     the item
     * @param variants creates one stack per variant, called once when they are first shown
     */
    public static void register(Item item, Supplier<List<ItemStack>> variants) {
        VARIANTS.put(item, variants);
    }

    /**
     * Returns the variants of an item.
     *
     * @param stack a stack of the item
     * @return one stack per variant, not to be changed; empty if the item has none
     */
    public static List<ItemStack> get(ItemStack stack) {
        Supplier<List<ItemStack>> variants = VARIANTS.get(stack.getItem());

        return variants == null ? List.of() : CREATED.computeIfAbsent(stack.getItem(), item -> List.copyOf(variants.get()));
    }
}
