package dev.artorias.obsidia.core.client.guide;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A number of the described thing: its name on the left, the value on the right and dots between them.
 */
final class StatBlock extends GuideBlock {
    private static final int HEIGHT = 11;
    private static final int DOT_STEP = 4;
    private static final int DOT_GAP = 3;
    private static final int DOT_TOP = 6;

    private final GuideStyle style;
    private final Component name;
    private final Component value;

    /**
     * Creates the row.
     *
     * @param style style of the pages
     * @param name  what the number is
     * @param value the number with its unit
     */
    StatBlock(GuideStyle style, Component name, Component value) {
        super(HEIGHT);
        this.style = style;
        this.name = name;
        this.value = value;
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
        int valueX = x + this.style.width() - font.width(this.value);

        graphics.drawString(font, this.name, x, y, GuideStyle.TEXT_COLOR, false);
        graphics.drawString(font, this.value, valueX, y, this.style.accent(), false);
        drawDots(graphics, x + font.width(this.name) + DOT_GAP, valueX - DOT_GAP, y + DOT_TOP);
    }

    /**
     * Draws dots that lead the eye from a name to its value.
     *
     * @param graphics GUI graphics to draw with
     * @param left     where the dots may begin
     * @param right    where they end
     * @param y        their top edge
     */
    static void drawDots(GuiGraphics graphics, int left, int right, int y) {
        for (int dot = right; dot > left; dot -= DOT_STEP) {
            graphics.fill(dot - 1, y, dot, y + 1, GuideStyle.LINE_COLOR);
        }
    }
}
