package dev.artorias.obsidia.furniture.item;

import dev.artorias.obsidia.furniture.block.TableCover;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Runner or tablecloth in one of the patterns. Its colour is the vanilla component {@code base_color}, white by default. The table it is
 * used on lays it.
 */
public class TableClothItem extends Item {
    private final TableCover cover;

    /**
     * Creates the item.
     *
     * @param properties item properties
     * @param cover      what it looks like on a table
     */
    public TableClothItem(Properties properties, TableCover cover) {
        super(properties.component(DataComponents.BASE_COLOR, DyeColor.WHITE));
        this.cover = cover;
    }

    /**
     * Returns what the cloth looks like on a table.
     *
     * @return the cover
     */
    public TableCover getCover() {
        return this.cover;
    }

    /**
     * Returns the colour of a cloth.
     *
     * @param stack the cloth
     * @return its colour
     */
    public static DyeColor getColor(ItemStack stack) {
        return stack.getOrDefault(DataComponents.BASE_COLOR, DyeColor.WHITE);
    }

    /**
     * Creates one cloth of a colour.
     *
     * @param color the colour
     * @return the cloth
     */
    public ItemStack create(DyeColor color) {
        ItemStack stack = new ItemStack(this);

        stack.set(DataComponents.BASE_COLOR, color);
        return stack;
    }

    /**
     * Creates the cloth in every colour.
     *
     * @return one cloth per colour
     */
    public List<ItemStack> createAll() {
        return Arrays.stream(DyeColor.values()).map(this::create).toList();
    }
}
