package dev.artorias.obsidia.core.client.guide;

import net.minecraft.client.gui.Font;

/**
 * What the blocks of a guide are laid out and drawn with.
 *
 * @param font   font of the texts
 * @param width  width of the text on a page
 * @param accent colour of titles and key names, RGB
 */
public record GuideStyle(Font font, int width, int accent) {
    /**
     * Colour of the text, ink on parchment.
     */
    public static final int TEXT_COLOR = 0x3B2A1A;
    /**
     * Opaque colour of thin lines and borders.
     */
    public static final int LINE_COLOR = 0xFFB0905F;
    /**
     * Opaque colour of the ground of pictures and slots, darker than the page.
     */
    public static final int GROUND_COLOR = 0xFFE0C898;
    /**
     * Height of a line of text with the space below it.
     */
    public static final int LINE_HEIGHT = 10;
    /**
     * Width and height of an item drawn like in a slot.
     */
    public static final int ITEM_SIZE = 16;
}
