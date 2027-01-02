package dev.artorias.obsidia.core.client.guide;

/**
 * Piece of a page that is never split: a paragraph, a picture, a recipe.
 */
public abstract class GuideBlock {
    private final int height;

    /**
     * Creates a block.
     *
     * @param height height it takes up on the page
     */
    protected GuideBlock(int height) {
        this.height = height;
    }

    /**
     * Returns the height the block takes up.
     *
     * @return height
     */
    public int getHeight() {
        return this.height;
    }

    /**
     * Returns the height that has to be free for the block to stay on the page; more than its own height keeps it
     * together with what follows, less lets the space below it hang over the end of the page.
     *
     * @return needed height
     */
    public int getNeededHeight() {
        return this.height;
    }

    /**
     * Draws the block.
     *
     * @param view the frame
     * @param x    left edge in the book
     * @param y    top edge in the book
     */
    public abstract void render(GuideView view, int x, int y);

    /**
     * Handles a left click on the block. A block that takes it also gets the drag that follows.
     *
     * @param x x of the mouse in the block
     * @param y y of the mouse in the block
     * @return true if the block used the click
     */
    public boolean click(double x, double y) {
        return false;
    }

    /**
     * Handles the mouse being dragged after a click the block used.
     *
     * @param distance distance moved to the right
     */
    public void drag(double distance) {
    }

    /**
     * Ends the drag.
     */
    public void release() {
    }
}
