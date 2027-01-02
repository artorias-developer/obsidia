package dev.artorias.obsidia.core.client.guide;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * Title of a chapter in the middle of the page with a line and a diamond below it.
 */
final class TitleBlock extends GuideBlock {
    private static final int ORNAMENT_HEIGHT = 11;
    private static final int DIAMOND_SIZE = 2;
    private static final int DIAMOND_GAP = 3;
    private static final int OPAQUE = 0xFF000000;

    private final GuideStyle style;
    private final List<FormattedCharSequence> lines;

    /**
     * Creates the title.
     *
     * @param style style of the pages
     * @param lines lines of the title
     */
    private TitleBlock(GuideStyle style, List<FormattedCharSequence> lines) {
        super(lines.size() * GuideStyle.LINE_HEIGHT + ORNAMENT_HEIGHT);
        this.style = style;
        this.lines = lines;
    }

    /**
     * Creates the title, broken into lines where it is wider than the page.
     *
     * @param style style of the pages
     * @param title the text
     * @return the block
     */
    static TitleBlock of(GuideStyle style, Component title) {
        return new TitleBlock(style, style.font().split(title.copy().withStyle(ChatFormatting.BOLD), style.width()));
    }

    /**
     * Draws the lines and the ornament.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        GuiGraphics graphics = view.getGraphics();
        int middle = x + this.style.width() / 2;
        int lineY = y;

        for (FormattedCharSequence line : this.lines) {
            graphics.drawString(this.style.font(), line, middle - this.style.font().width(line) / 2, lineY, this.style.accent(), false);
            lineY += GuideStyle.LINE_HEIGHT;
        }

        int ornament = lineY + DIAMOND_SIZE;

        graphics.fill(x, ornament, middle - DIAMOND_SIZE - DIAMOND_GAP, ornament + 1, GuideStyle.LINE_COLOR);
        graphics.fill(middle + DIAMOND_SIZE + DIAMOND_GAP + 1, ornament, x + this.style.width(), ornament + 1, GuideStyle.LINE_COLOR);

        drawDiamond(graphics, middle, ornament, DIAMOND_SIZE, this.style.accent());
    }

    /**
     * Draws a diamond.
     *
     * @param graphics GUI graphics to draw with
     * @param x        its middle
     * @param y        its middle
     * @param size     pixels from the middle to a corner
     * @param color    its colour, RGB
     */
    static void drawDiamond(GuiGraphics graphics, int x, int y, int size, int color) {
        for (int row = -size; row <= size; row++) {
            int half = size - Math.abs(row);

            graphics.fill(x - half, y + row, x + half + 1, y + row + 1, OPAQUE | color);
        }
    }
}
