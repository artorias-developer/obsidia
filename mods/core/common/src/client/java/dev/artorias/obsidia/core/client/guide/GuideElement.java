package dev.artorias.obsidia.core.client.guide;

import java.util.function.Consumer;

/**
 * Part of a chapter, turned into blocks when the book is opened and the width of a page and the language are known.
 */
@FunctionalInterface
interface GuideElement {
    /**
     * Creates the blocks of the part.
     *
     * @param style  style of the pages
     * @param blocks takes the blocks from top to bottom
     */
    void layout(GuideStyle style, Consumer<GuideBlock> blocks);
}
