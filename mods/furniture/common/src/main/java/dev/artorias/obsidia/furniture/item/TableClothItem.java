package dev.artorias.obsidia.furniture.item;

import dev.artorias.obsidia.furniture.ObsidiaFurniture;
import dev.artorias.obsidia.furniture.block.TableCover;
import java.util.Arrays;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Runner or tablecloth in one of the patterns. Its colour is in the item tag {@code obsidia_furniture:color}, without it the cloth
 * is white. The table it is used on lays it.
 */
public class TableClothItem extends Item {
    private static final String COLOR_KEY = ObsidiaFurniture.MOD_ID + ":color";

    private final TableCover cover;

    /**
     * Creates the item.
     *
     * @param properties item properties
     * @param cover      what it looks like on a table
     */
    public TableClothItem(Properties properties, TableCover cover) {
        super(properties);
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
        CompoundTag tag = stack.getTag();
        return tag == null ? DyeColor.WHITE : DyeColor.byId(tag.getByte(COLOR_KEY));
    }

    /**
     * Dyes a cloth. A white one has no tag, so it stacks with every other white one.
     *
     * @param stack the cloth
     * @param color its new colour
     */
    public static void setColor(ItemStack stack, DyeColor color) {
        if (color == DyeColor.WHITE)
            stack.removeTagKey(COLOR_KEY);
        else
            stack.getOrCreateTag().putByte(COLOR_KEY, (byte) color.getId());
    }

    /**
     * Creates one cloth of a colour.
     *
     * @param color the colour
     * @return the cloth
     */
    public ItemStack create(DyeColor color) {
        ItemStack stack = new ItemStack(this);

        setColor(stack, color);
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
