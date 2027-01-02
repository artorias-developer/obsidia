package dev.artorias.obsidia.core.client.guide;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import net.minecraft.network.chat.Component;

/**
 * The laid out pages of a guide: the title page, the contents and the chapters, each of which begins on a left page and keeps
 * its sections whole. Laid out once when
 * the book is opened.
 */
final class GuidePages {
    private static final String CONTENTS_KEY = "guide.obsidia_core.contents";

    private static final int SECTION_GAP = 6;

    private final int height;
    private final List<List<Placed>> pages = new ArrayList<>();
    private final int[] starts;
    private final String[] numbers;
    private int used;
    private boolean headed;

    /**
     * Lays out a guide.
     *
     * @param guide  the guide
     * @param style  style of the pages
     * @param height height of the text on a page
     * @param opener opens the chapter with an index
     */
    GuidePages(Guide guide, GuideStyle style, int height, IntConsumer opener) {
        List<GuideChapter> chapters = guide.getChapters();
        TitleBlock contents = TitleBlock.of(style, Component.translatable(CONTENTS_KEY));

        this.height = height;
        this.starts = new int[chapters.size()];
        startPage();
        place(new CoverBlock(style, guide, height));
        startPage();
        place(contents);
        place(new ContentsBlock(style, chapters, this.starts, opener, height - contents.getHeight()));

        for (int index = 0; index < chapters.size(); index++) {
            if (this.pages.size() % 2 != 0)
                startPage();

            startPage();
            this.starts[index] = this.pages.size() - 1;
            place(TitleBlock.of(style, chapters.get(index).getTitle()));
            this.headed = true;

            for (GuideSection section : chapters.get(index).getSections()) {
                placeSection(section.layout(style));
            }
        }

        if (this.pages.size() % 2 != 0)
            startPage();

        this.numbers = new String[this.pages.size()];

        for (int page = 0; page < this.numbers.length; page++) {
            this.numbers[page] = Integer.toString(page + 1);
        }
    }

    /**
     * Begins the next page.
     */
    private void startPage() {
        this.pages.add(new ArrayList<>());
        this.used = 0;
    }

    /**
     * Puts a section below the last one, on the next page if the rest of this one is too short for all of it.
     *
     * @param blocks the blocks of the section
     */
    private void placeSection(List<GuideBlock> blocks) {
        if (blocks.isEmpty())
            return;

        GuideBlock last = blocks.get(blocks.size() - 1);
        int needed = blocks.stream().mapToInt(GuideBlock::getHeight).sum() - last.getHeight() + last.getNeededHeight();

        if (this.headed)
            this.headed = false;
        else if (this.used + SECTION_GAP + needed > this.height)
            startPage();
        else if (this.used > 0)
            this.used += SECTION_GAP;

        blocks.forEach(this::place);
    }

    /**
     * Puts a block below the last one, on the next page if it does not fit.
     *
     * @param block the block
     */
    private void place(GuideBlock block) {
        if (this.used > 0 && this.used + block.getNeededHeight() > this.height)
            startPage();

        this.pages.get(this.pages.size() - 1).add(new Placed(block, this.used));
        this.used += block.getHeight();
    }

    /**
     * Returns the blocks of a page.
     *
     * @param page index of the page
     * @return its blocks, empty for a page behind the last one
     */
    List<Placed> getBlocks(int page) {
        return page < this.pages.size() ? this.pages.get(page) : List.of();
    }

    /**
     * Returns the number of pages, always even.
     *
     * @return number of pages
     */
    int size() {
        return this.pages.size();
    }

    /**
     * Returns the number printed on a page.
     *
     * @param page index of the page
     * @return the number, counted from 1
     */
    String getNumber(int page) {
        return this.numbers[page];
    }

    /**
     * Returns the page a chapter begins on.
     *
     * @param chapter index of the chapter
     * @return index of the page
     */
    int getStart(int chapter) {
        return this.starts[chapter];
    }

    /**
     * Returns the chapter a page belongs to.
     *
     * @param page index of the page
     * @return index of the chapter, -1 before the first one
     */
    int getChapter(int page) {
        int chapter = -1;

        while (chapter + 1 < this.starts.length && this.starts[chapter + 1] <= page) {
            chapter++;
        }

        return chapter;
    }

    /**
     * A block and its place on a page.
     *
     * @param block the block
     * @param y     its top edge, from the top of the text
     */
    record Placed(GuideBlock block, int y) {
    }
}
