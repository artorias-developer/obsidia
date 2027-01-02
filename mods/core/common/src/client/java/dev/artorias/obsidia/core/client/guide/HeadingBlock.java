package dev.artorias.obsidia.core.client.guide;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * Heading of a section: bold, with a thin line from its end to the edge of the page.
 */
final class HeadingBlock extends GuideBlock {
    private static final int HEIGHT = 15;
    private static final int FOLLOWING = 24;
    private static final int LINE_GAP = 4;
    private static final int LINE_TOP = 4;

    private final GuideStyle style;
    private final Component text;

    /**
     * Creates the heading.
     *
     * @param style style of the pages
     * @param text  the text, which has to fit one line
     */
    HeadingBlock(GuideStyle style, Component text) {
        super(HEIGHT);
        this.style = style;
        this.text = text.copy().withStyle(ChatFormatting.BOLD);
    }

    /**
     * Keeps the heading together with the first lines below it, for a section longer than a page.
     *
     * @return needed height
     */
    @Override
    public int getNeededHeight() {
        return HEIGHT + FOLLOWING;
    }

    /**
     * Draws the block.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        GuiGraphics graphics = view.getGraphics();
        Font font = this.style.font();
        int lineX = x + font.width(this.text) + LINE_GAP;

        graphics.drawString(font, this.text, x, y, this.style.accent(), false);

        if (lineX < x + this.style.width())
            graphics.fill(lineX, y + LINE_TOP, x + this.style.width(), y + LINE_TOP + 1, GuideStyle.LINE_COLOR);
    }
}
