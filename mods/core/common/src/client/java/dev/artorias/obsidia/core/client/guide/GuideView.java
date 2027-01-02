package dev.artorias.obsidia.core.client.guide;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * One frame of an open guide: what its blocks draw with and where the mouse is, in coordinates of the book. A block
 * under the mouse leaves its tooltip here; the screen draws it over the whole book.
 */
public final class GuideView {
    private final GuiGraphics graphics;
    private final double mouseX;
    private final double mouseY;
    private @Nullable ItemStack item;
    private @Nullable Component text;

    /**
     * Creates the view of one frame.
     *
     * @param graphics GUI graphics moved to the corner of the book
     * @param mouseX   x of the mouse in the book
     * @param mouseY   y of the mouse in the book
     */
    public GuideView(GuiGraphics graphics, double mouseX, double mouseY) {
        this.graphics = graphics;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    /**
     * Returns what the frame is drawn with.
     *
     * @return GUI graphics
     */
    public GuiGraphics getGraphics() {
        return this.graphics;
    }

    /**
     * Tells whether the mouse is over an area.
     *
     * @param x      left edge
     * @param y      top edge
     * @param width  width
     * @param height height
     * @return true if it is
     */
    public boolean isOver(int x, int y, int width, int height) {
        return contains(this.mouseX - x, this.mouseY - y, width, height);
    }

    /**
     * Tells whether a point lies in an area at the origin.
     *
     * @param x      x of the point
     * @param y      y of the point
     * @param width  width of the area
     * @param height height of the area
     * @return true if it does
     */
    public static boolean contains(double x, double y, int width, int height) {
        return x >= 0.0 && y >= 0.0 && x < width && y < height;
    }

    /**
     * Draws an item like in a slot and shows its tooltip under the mouse.
     *
     * @param stack the item
     * @param x     left edge
     * @param y     top edge
     */
    public void drawItem(ItemStack stack, int x, int y) {
        this.graphics.renderFakeItem(stack, x, y);

        if (!stack.isEmpty() && isOver(x, y, GuideStyle.ITEM_SIZE, GuideStyle.ITEM_SIZE))
            this.item = stack;
    }

    /**
     * Shows a line of text at the mouse in this frame.
     *
     * @param tooltip the text
     */
    public void setTooltip(Component tooltip) {
        this.text = tooltip;
    }

    /**
     * Returns the item whose tooltip is shown.
     *
     * @return the item, or null
     */
    public @Nullable ItemStack getItem() {
        return this.item;
    }

    /**
     * Returns the text shown at the mouse.
     *
     * @return the text, or null
     */
    public @Nullable Component getText() {
        return this.text;
    }
}
