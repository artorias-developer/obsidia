package dev.artorias.obsidia.core.client.guide;

import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.jetbrains.annotations.Nullable;

/**
 * A paragraph, alone, behind the number of a step or behind the diamond of a list. It always stays on one page.
 */
final class ParagraphBlock extends GuideBlock {
    private static final int STEP_INDENT = 12;
    private static final int POINT_INDENT = 9;
    private static final int SPACE_BELOW = 4;
    private static final int DIAMOND_SIZE = 2;
    private static final int DIAMOND_MIDDLE = 4;

    private final GuideStyle style;
    private final @Nullable String number;
    private final int indent;
    private final List<FormattedCharSequence> lines;

    /**
     * Creates the paragraph.
     *
     * @param style  style of the pages
     * @param number number in front, or null for none
     * @param indent space left of the text
     * @param text   the text
     */
    private ParagraphBlock(GuideStyle style, @Nullable String number, int indent, Component text) {
        this(style, number, indent, style.font().split(text, style.width() - indent));
    }

    /**
     * Creates the paragraph from its lines.
     *
     * @param style  style of the pages
     * @param number number in front, or null for none
     * @param indent space left of the text
     * @param lines  the lines
     */
    private ParagraphBlock(GuideStyle style, @Nullable String number, int indent, List<FormattedCharSequence> lines) {
        super(lines.size() * GuideStyle.LINE_HEIGHT + SPACE_BELOW);
        this.style = style;
        this.number = number;
        this.indent = indent;
        this.lines = lines;
    }

    /**
     * Lets the space below hang over the end of a page.
     *
     * @return height of the lines
     */
    @Override
    public int getNeededHeight() {
        return getHeight() - SPACE_BELOW;
    }

    /**
     * Creates a paragraph without anything in front.
     *
     * @param style style of the pages
     * @param text  the text
     * @return the block
     */
    static ParagraphBlock plain(GuideStyle style, Component text) {
        return new ParagraphBlock(style, null, 0, text);
    }

    /**
     * Creates a step of an instruction.
     *
     * @param style  style of the pages
     * @param number number of the step
     * @param text   the text
     * @return the block
     */
    static ParagraphBlock step(GuideStyle style, int number, Component text) {
        return new ParagraphBlock(style, number + ".", STEP_INDENT, text);
    }

    /**
     * Creates a point of a list.
     *
     * @param style style of the pages
     * @param text  the text
     * @return the block
     */
    static ParagraphBlock point(GuideStyle style, Component text) {
        return new ParagraphBlock(style, null, POINT_INDENT, text);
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

        if (this.number != null)
            graphics.drawString(this.style.font(), this.number, x, y, this.style.accent(), false);
        else if (this.indent > 0)
            TitleBlock.drawDiamond(graphics, x + DIAMOND_SIZE, y + DIAMOND_MIDDLE - 1, DIAMOND_SIZE, this.style.accent());

        for (int index = 0; index < this.lines.size(); index++) {
            graphics.drawString(this.style.font(), this.lines.get(index), x + this.indent, y + index * GuideStyle.LINE_HEIGHT, GuideStyle.TEXT_COLOR, false);
        }
    }
}
