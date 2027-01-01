package dev.artorias.obsidia.furniture.client;

import dev.artorias.obsidia.furniture.block.entity.ClothBlockEntity;
import dev.artorias.obsidia.furniture.item.TableClothItem;
import net.minecraft.core.BlockPos;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Colours of the cloths: every dye gives the cloth its tone and the pattern a second one that goes with it. The textures are grey and are
 * tinted while the chunk is built.
 */
public final class ClothColors {
    private static final int NO_TINT = -1;
    private static final int CLOTH_TINT = 1;
    private static final int PATTERN_TINT = 2;

    /**
     * Prevents instantiation; the class only holds the colours.
     */
    private ClothColors() {
    }

    /**
     * Returns the colour of a face of a table.
     *
     * @param state     unused
     * @param level     level of the table, {@code null} outside a level
     * @param pos       its position, {@code null} outside a level
     * @param tintIndex number of the tint in the model
     * @return the colour, or -1 for the wood
     */
    public static int getBlockColor(BlockState state, @Nullable BlockAndTintGetter level, @Nullable BlockPos pos, int tintIndex) {
        if (level == null || pos == null || tintIndex != CLOTH_TINT && tintIndex != PATTERN_TINT)
            return NO_TINT;

        DyeColor color = level.getBlockEntity(pos) instanceof ClothBlockEntity cloth ? cloth.getColor() : DyeColor.WHITE;

        return tintIndex == CLOTH_TINT ? getClothColor(color) : getPatternColor(color);
    }

    /**
     * Returns the colour of a layer of an icon.
     *
     * @param stack the cloth
     * @param layer 0 for the cloth, 1 for the pattern
     * @return the opaque colour
     */
    public static int getItemColor(ItemStack stack, int layer) {
        DyeColor color = TableClothItem.getColor(stack);

        return FastColor.ARGB32.opaque(layer == 0 ? getClothColor(color) : getPatternColor(color));
    }

    /**
     * Returns the tone of a dyed cloth.
     *
     * @param color the dye
     * @return the tone as RGB
     */
    private static int getClothColor(DyeColor color) {
        return switch (color) {
            case WHITE -> 0xE8E1D1;
            case ORANGE -> 0xB46C38;
            case MAGENTA -> 0x8A4B72;
            case LIGHT_BLUE -> 0x7C9BAA;
            case YELLOW -> 0xD3A443;
            case LIME -> 0x8A994A;
            case PINK -> 0xC58D90;
            case GRAY -> 0x5B5C5E;
            case LIGHT_GRAY -> 0xA6A297;
            case CYAN -> 0x487376;
            case PURPLE -> 0x60466F;
            case BLUE -> 0x4E6078;
            case BROWN -> 0x704D35;
            case GREEN -> 0x62704A;
            case RED -> 0x8A3F31;
            case BLACK -> 0x343137;
        };
    }

    /**
     * Returns the tone of the pattern on a dyed cloth.
     *
     * @param color the dye
     * @return the tone as RGB
     */
    private static int getPatternColor(DyeColor color) {
        return switch (color) {
            case WHITE -> 0x94463A;
            case ORANGE -> 0xF0DDB2;
            case MAGENTA -> 0xEBD3C6;
            case LIGHT_BLUE -> 0xF0EBDC;
            case YELLOW -> 0x7C3828;
            case LIME -> 0xEFE8C0;
            case PINK -> 0xF5E8DE;
            case GRAY -> 0xD3CCBA;
            case LIGHT_GRAY -> 0x56565A;
            case CYAN -> 0xE6D298;
            case PURPLE -> 0xE2B65C;
            case BLUE -> 0xE2B65C;
            case BROWN -> 0xE3CA99;
            case GREEN -> 0xE4C068;
            case RED -> 0xE4B75A;
            case BLACK -> 0xE0AE49;
        };
    }
}
