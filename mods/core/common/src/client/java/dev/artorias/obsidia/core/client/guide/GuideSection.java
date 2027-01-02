package dev.artorias.obsidia.core.client.guide;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Section of a chapter: a heading and what belongs to it. A section moves to the next page as a whole when the rest of a page is too short
 * for it.
 */
final class GuideSection {
    private final @Nullable Component heading;
    private final List<GuideElement> elements = new ArrayList<>();
    private final List<KeyMapping[]> keys = new ArrayList<>();
    private int steps;

    /**
     * Creates an empty section.
     *
     * @param heading its heading, or null for the beginning of a chapter
     */
    GuideSection(@Nullable Component heading) {
        this.heading = heading;
    }

    /**
     * Adds a part to the end.
     *
     * @param element the part
     */
    void add(GuideElement element) {
        this.elements.add(element);
    }

    /**
     * Notes keys shown in the section, whose texts all begin in one column.
     *
     * @param mappings key mappings pressed together
     */
    void addKeys(KeyMapping... mappings) {
        this.keys.add(mappings);
    }

    /**
     * Returns the keys of the section.
     *
     * @return the key mappings of every row
     */
    List<KeyMapping[]> getKeys() {
        return this.keys;
    }

    /**
     * Counts a step of the instruction in the section.
     *
     * @return number of the new step, from 1
     */
    int nextStep() {
        return ++this.steps;
    }

    /**
     * Creates the blocks of the section.
     *
     * @param style style of the pages
     * @return the blocks from top to bottom, empty if the section has nothing to show
     */
    List<GuideBlock> layout(GuideStyle style) {
        List<GuideBlock> blocks = new ArrayList<>();

        for (GuideElement element : this.elements) {
            element.layout(style, blocks::add);
        }

        if (this.heading != null && !blocks.isEmpty())
            blocks.addFirst(new HeadingBlock(style, this.heading));

        return blocks;
    }
}
