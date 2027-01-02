package dev.artorias.obsidia.core.client.guide;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

/**
 * The title page: the emblem of the mod, its name, a line about it and how to use the book.
 */
final class CoverBlock extends GuideBlock {
    private static final int EMBLEM_SIZE = 64;
    private static final int EMBLEM_TOP = 2;
    private static final int TITLE_TOP = EMBLEM_TOP + EMBLEM_SIZE + 6;
    private static final int TEXT_GAP = 5;

    private final GuideStyle style;
    private final Guide guide;
    private final TitleBlock title;
    private final List<FormattedCharSequence> lines = new ArrayList<>();

    /**
     * Creates the title page.
     *
     * @param style  style of the pages
     * @param guide  the guide
     * @param height height of the page
     */
    CoverBlock(GuideStyle style, Guide guide, int height) {
        super(height);
        this.style = style;
        this.guide = guide;
        this.title = TitleBlock.of(style, Component.translatable("itemGroup." + guide.getModId()));
        this.lines.addAll(style.font().split(Component.translatable(guide.getKey("subtitle")), style.width()));
    }

    /**
     * Draws the page with everything in its middle; the notes stand at its bottom.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    @Override
    public void render(GuideView view, int x, int y) {
        GuiGraphics graphics = view.getGraphics();
        int titleY = y + TITLE_TOP;
        int subtitleY = titleY + this.title.getHeight() + TEXT_GAP;

        graphics.blit(this.guide.getEmblem(), x + (this.style.width() - EMBLEM_SIZE) / 2, y + EMBLEM_TOP, 0.0F, 0.0F, EMBLEM_SIZE, EMBLEM_SIZE,
                EMBLEM_SIZE, EMBLEM_SIZE);
        this.title.render(view, x, titleY);

        for (int index = 0; index < this.lines.size(); index++) {
            FormattedCharSequence line = this.lines.get(index);
            int lineY = subtitleY + index * GuideStyle.LINE_HEIGHT;

            graphics.drawString(this.style.font(), line, x + (this.style.width() - this.style.font().width(line)) / 2, lineY, GuideStyle.TEXT_COLOR, false);
        }
    }
}
