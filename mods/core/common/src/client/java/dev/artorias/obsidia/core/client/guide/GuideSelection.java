package dev.artorias.obsidia.core.client.guide;

/**
 * Which entry of a gallery is shown, shared by its picture and its recipe.
 */
final class GuideSelection {
    private int index;

    /**
     * Creates the selection with the first entry shown.
     */
    GuideSelection() {
    }

    /**
     * Returns the shown entry.
     *
     * @return its index
     */
    int get() {
        return this.index;
    }

    /**
     * Shows another entry.
     *
     * @param selected its index
     */
    void set(int selected) {
        this.index = selected;
    }
}
