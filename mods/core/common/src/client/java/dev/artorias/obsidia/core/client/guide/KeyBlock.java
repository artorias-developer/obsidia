package dev.artorias.obsidia.core.client.guide;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * A key, or several pressed together, drawn as key caps with what it does beside them; below them where the caps leave a long text little room.
 */
final class KeyBlock extends GuideBlock {
    private static final int CAP_HEIGHT = 13;
    private static final int CAP_PADDING = 4;
    private static final int CAP_EDGE = 3;
    private static final int PLUS_WIDTH = 9;
    private static final int TEXT_GAP = 5;
    private static final int TEXT_TOP = 2;
    private static final int SPACE_BELOW = 4;
    private static final int MIN_TEXT_WIDTH = 80;
    private static final int MAX_COLUMN = 44;
    private static final int CAP_BORDER = 0xFF6B4A2C;
    private static final int CAP_FACE = 0xFFFBF1D6;
    private static final int CAP_SIDE = 0xFFC4A77A;

    private final GuideStyle style;
    private final List<Component> keys;
    private final List<FormattedCharSequence> lines;
    private final int textX;
    private final int textY;

    /**
     * Creates the block.
     *
     * @param style style of the pages
     * @param keys  names of the keys pressed together
     * @param lines lines of the text
     * @param textX left edge of the text in the block
     * @param textY top edge of the text in the block
     */
    private KeyBlock(GuideStyle style, List<Component> keys, List<FormattedCharSequence> lines, int textX, int textY) {
        super(Math.max(CAP_HEIGHT, textY + lines.size() * GuideStyle.LINE_HEIGHT) + SPACE_BELOW);
        this.style = style;
        this.keys = keys;
        this.lines = lines;
        this.textX = textX;
        this.textY = textY;
    }

    /**
     * Creates the block. The text stands beside the caps, below them where the caps leave a long text little room.
     *
     * @param style  style of the pages
     * @param keys   names of the keys
     * @param action what the keys do
     * @param column where the texts of the section begin at least
     * @return the block
     */
    static KeyBlock of(GuideStyle style, List<Component> keys, Component action, int column) {
        Font font = style.font();
        int beside = Math.max(column, getCapsWidth(font, keys) + TEXT_GAP);
        int room = style.width() - beside;
        boolean below = room < MIN_TEXT_WIDTH && font.width(action) > room;
        int textX = below ? 0 : beside;

        return new KeyBlock(style, keys, font.split(action, style.width() - textX), textX, below ? CAP_HEIGHT + TEXT_TOP : TEXT_TOP);
    }

    /**
     * Returns where the texts of a section begin, so that they stand in one column. Wide caps do not count.
     *
     * @param style style of the pages
     * @param rows  names of the keys of every row
     * @return left edge of the texts
     */
    static int getColumn(GuideStyle style, List<List<Component>> rows) {
        return rows.stream().mapToInt(row -> getCapsWidth(style.font(), row)).filter(width -> width <= MAX_COLUMN).max().orElse(0) + TEXT_GAP;
    }

    /**
     * Returns the width of the caps of a row with the plus signs between them.
     *
     * @param font font of the names
     * @param keys names of the keys
     * @return width of the row
     */
    private static int getCapsWidth(Font font, List<Component> keys) {
        return (keys.size() - 1) * PLUS_WIDTH + keys.stream().mapToInt(key -> getCapWidth(font, key)).sum();
    }

    /**
     * Returns the width of a key cap.
     *
     * @param font font of the name
     * @param key  name of the key
     * @return width of the cap, at least its height
     */
    private static int getCapWidth(Font font, Component key) {
        return Math.max(CAP_HEIGHT, font.width(key) + 2 * CAP_PADDING);
    }

    /**
     * Draws the caps and the text.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        GuiGraphics graphics = view.getGraphics();
        Font font = this.style.font();
        int capX = x;

        for (int index = 0; index < this.keys.size(); index++) {
            Component key = this.keys.get(index);
            int width = getCapWidth(font, key);

            if (index > 0) {
                graphics.drawString(font, "+", capX + 2, y + TEXT_TOP, GuideStyle.TEXT_COLOR, false);
                capX += PLUS_WIDTH;
            }

            graphics.fill(capX + 1, y, capX + width - 1, y + CAP_HEIGHT, CAP_BORDER);
            graphics.fill(capX, y + 1, capX + width, y + CAP_HEIGHT - 1, CAP_BORDER);
            graphics.fill(capX + 1, y + 1, capX + width - 1, y + CAP_HEIGHT - 1, CAP_SIDE);
            graphics.fill(capX + 1, y + 1, capX + width - 1, y + CAP_HEIGHT - CAP_EDGE, CAP_FACE);
            graphics.drawString(font, key, capX + (width - font.width(key) + 1) / 2, y + TEXT_TOP, this.style.accent(), false);
            capX += width;
        }

        for (int index = 0; index < this.lines.size(); index++) {
            graphics.drawString(font, this.lines.get(index), x + this.textX, y + this.textY + index * GuideStyle.LINE_HEIGHT, GuideStyle.TEXT_COLOR, false);
        }
    }
}
