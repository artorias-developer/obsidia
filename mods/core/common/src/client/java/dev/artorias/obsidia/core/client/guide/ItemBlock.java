package dev.artorias.obsidia.core.client.guide;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/**
 * An item in a slot with its name and a text about it on the right.
 */
final class ItemBlock extends GuideBlock {
    private static final int SLOT_SIZE = 18;
    private static final int TEXT_X = 23;
    private static final int SPACE_BELOW = 6;

    private final GuideStyle style;
    private final ItemStack stack;
    private final int nameLines;
    private final List<FormattedCharSequence> lines;

    /**
     * Creates the block.
     *
     * @param style     style of the pages
     * @param stack     the item
     * @param nameLines how many of the lines are the name
     * @param lines     lines of the name and the text
     */
    private ItemBlock(GuideStyle style, ItemStack stack, int nameLines, List<FormattedCharSequence> lines) {
        super(Math.max(SLOT_SIZE, lines.size() * GuideStyle.LINE_HEIGHT) + SPACE_BELOW);
        this.style = style;
        this.stack = stack;
        this.nameLines = nameLines;
        this.lines = lines;
    }

    /**
     * Creates the block.
     *
     * @param style style of the pages
     * @param stack the item
     * @param text  text about it
     * @return the block
     */
    static ItemBlock of(GuideStyle style, ItemStack stack, Component text) {
        int width = style.width() - TEXT_X;
        List<FormattedCharSequence> lines = new ArrayList<>(style.font().split(stack.getHoverName().copy().withStyle(ChatFormatting.BOLD), width));
        int nameLines = lines.size();

        lines.addAll(style.font().split(text, width));
        return new ItemBlock(style, stack, nameLines, lines);
    }

    /**
     * Draws a slot, a dark square with a border.
     *
     * @param graphics GUI graphics to draw with
     * @param x        left edge
     * @param y        top edge
     * @param size     width and height
     */
    static void drawSlot(GuiGraphics graphics, int x, int y, int size) {
        graphics.fill(x, y, x + size, y + size, GuideStyle.LINE_COLOR);
        graphics.fill(x + 1, y + 1, x + size - 1, y + size - 1, GuideStyle.GROUND_COLOR);
    }

    /**
     * Draws the slot, the item and the text.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        drawSlot(view.getGraphics(), x, y, SLOT_SIZE);
        view.drawItem(this.stack, x + 1, y + 1);

        for (int index = 0; index < this.lines.size(); index++) {
            view.getGraphics().drawString(this.style.font(), this.lines.get(index), x + TEXT_X, y + index * GuideStyle.LINE_HEIGHT,
                    index < this.nameLines ? this.style.accent() : GuideStyle.TEXT_COLOR, false);
        }
    }
}
