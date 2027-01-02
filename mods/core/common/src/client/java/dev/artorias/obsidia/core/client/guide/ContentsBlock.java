package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The table of contents: every chapter with its item, dots and the number of its page,
 * a line between the groups. A click opens the chapter.
 */
final class ContentsBlock extends GuideBlock {
    private static final int MAX_ROW_HEIGHT = 14;
    private static final int GROUP_GAP = 8;
    private static final int EDGE = 6;
    private static final int TEXT_X = 10;
    private static final int TEXT_HEIGHT = 8;
    private static final int ICON_SIZE = 8;
    private static final int DOT_GAP = 3;
    private static final float ICON_SCALE = 0.5F;

    private final GuideStyle style;
    private final List<GuideChapter> chapters;
    private final int[] pages;
    private final IntConsumer opener;
    private final int rowHeight;
    private final int[] rows;
    private final String[] numbers;

    /**
     * Creates the contents.
     *
     * @param style    style of the pages
     * @param chapters the chapters
     * @param pages    page each chapter begins on, filled in while the book is laid out
     * @param opener   opens the chapter with an index
     * @param height   height left on the page
     */
    ContentsBlock(GuideStyle style, List<GuideChapter> chapters, int[] pages, IntConsumer opener, int height) {
        super(height);
        this.style = style;
        this.chapters = chapters;
        this.pages = pages;
        this.opener = opener;

        int gaps = (int) chapters.stream().filter(GuideChapter::isFirstOfGroup).count() * GROUP_GAP;

        this.rowHeight = Math.min(MAX_ROW_HEIGHT, (height - gaps) / Math.max(1, chapters.size()));
        this.rows = new int[chapters.size()];
        this.numbers = new String[chapters.size()];

        for (int index = 0, rowY = 0; index < this.rows.length; index++, rowY += this.rowHeight) {
            if (chapters.get(index).isFirstOfGroup())
                rowY += GROUP_GAP;

            this.rows[index] = rowY;
        }
    }

    /**
     * Draws the rows, a little wider than the text of other pages for long titles, the one under the mouse in the colour of titles.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        GuiGraphics graphics = view.getGraphics();
        Font font = this.style.font();
        int left = x - EDGE;
        int width = this.style.width() + 2 * EDGE;

        if (this.numbers.length > 0 && this.numbers[0] == null)
            Arrays.setAll(this.numbers, index -> Integer.toString(this.pages[index] + 1));

        for (int index = 0; index < this.chapters.size(); index++) {
            GuideChapter chapter = this.chapters.get(index);
            int rowY = y + this.rows[index];
            int textY = rowY + (this.rowHeight - TEXT_HEIGHT) / 2;
            int color = view.isOver(left, rowY, width, this.rowHeight) ? this.style.accent() : GuideStyle.TEXT_COLOR;
            String page = this.numbers[index];
            int pageX = left + width - font.width(page);

            drawIcon(graphics, chapter, left, rowY + (this.rowHeight - ICON_SIZE) / 2);
            drawTitle(graphics, chapter.getTitle(), left + TEXT_X, textY, pageX - DOT_GAP - left - TEXT_X, color);
            graphics.drawString(font, page, pageX, textY, color, false);

            StatBlock.drawDots(graphics, left + TEXT_X + font.width(chapter.getTitle()) + DOT_GAP, pageX - DOT_GAP, textY + TEXT_HEIGHT - 2);

            if (chapter.isFirstOfGroup())
                graphics.fill(left, rowY - GROUP_GAP / 2, left + width, rowY - GROUP_GAP / 2 + 1, GuideStyle.LINE_COLOR);
        }
    }

    /**
     * Draws the title of a chapter, narrower if it does not fit in front of the page number.
     *
     * @param graphics GUI graphics to draw with
     * @param title    the title
     * @param x        left edge
     * @param y        top edge
     * @param room     width it may take
     * @param color    colour of the text
     */
    private void drawTitle(GuiGraphics graphics, Component title, int x, int y, int room, int color) {
        Font font = this.style.font();
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(x, y, 0.0F);
        poseStack.scale(Math.min(1.0F, room / (float) font.width(title)), 1.0F, 1.0F);
        graphics.drawString(font, title, 0, 0, color, false);
        poseStack.popPose();
    }

    /**
     * Draws the item of a chapter at half its size.
     *
     * @param graphics GUI graphics to draw with
     * @param chapter  the chapter
     * @param x        left edge
     * @param y        top edge
     */
    private static void drawIcon(GuiGraphics graphics, GuideChapter chapter, int x, int y) {
        PoseStack poseStack = graphics.pose();

        poseStack.pushPose();
        poseStack.translate(x, y, 0.0F);
        poseStack.scale(ICON_SCALE, ICON_SCALE, ICON_SCALE);
        graphics.renderFakeItem(chapter.getIcon(), 0, 0);
        poseStack.popPose();
    }

    /**
     * Opens the clicked chapter.
     *
     * @param x x of the mouse in the block
     * @param y y of the mouse in the block
     * @return true if a chapter was clicked
     */
    @Override
    public boolean click(double x, double y) {
        for (int index = 0; index < this.rows.length; index++) {
            if (y >= this.rows[index] && y < this.rows[index] + this.rowHeight) {
                this.opener.accept(index);
                return true;
            }
        }

        return false;
    }
}
