package dev.artorias.obsidia.core.client.config;

import dev.artorias.obsidia.core.ObsidiaCore;
import java.util.Locale;

/**
 * Where a mod shows its hints on the screen, a setting of each mod. The names are those in the settings files.
 */
public enum HintPosition {
    /**
     * Upper left corner.
     */
    TOP_LEFT(0.0F, 0.0F),
    /**
     * Upper right corner, where vanilla shows effects.
     */
    TOP_RIGHT(1.0F, 0.0F),
    /**
     * Middle of the left edge.
     */
    LEFT(0.0F, 0.5F),
    /**
     * Middle of the right edge.
     */
    RIGHT(1.0F, 0.5F),
    /**
     * Lower left corner, where vanilla shows the chat.
     */
    BOTTOM_LEFT(0.0F, 1.0F),
    /**
     * Lower right corner, the default.
     */
    BOTTOM_RIGHT(1.0F, 1.0F),
    /**
     * Centred under the crosshair, below vanilla's attack indicator.
     */
    CROSSHAIR(0.5F, 0.5F);

    private static final int MARGIN = 4;
    private static final int BELOW_CROSSHAIR = 26;

    private final float horizontal;
    private final float vertical;

    /**
     * Creates a position.
     *
     * @param horizontal share of the free width left of the text, from 0 to 1
     * @param vertical   share of the free height above the text, from 0 to 1
     */
    HintPosition(float horizontal, float vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
    }

    /**
     * Returns the translation key of the name shown in the settings screen.
     *
     * @return {@code config.obsidia_core.hints.position.<name>}
     */
    public String getTranslationKey() {
        return "config." + ObsidiaCore.MOD_ID + ".hints.position." + name().toLowerCase(Locale.ROOT);
    }

    /**
     * Returns where a line starts.
     *
     * @param screenWidth width of the screen in GUI pixels
     * @param textWidth   width of the line
     * @return its left edge
     */
    public int getLeft(int screenWidth, int textWidth) {
        return MARGIN + (int) ((screenWidth - textWidth - 2 * MARGIN) * this.horizontal);
    }

    /**
     * Returns where the lines start.
     *
     * @param screenHeight height of the screen in GUI pixels
     * @param textHeight   height of all lines at this position
     * @return the top of the first line
     */
    public int getTop(int screenHeight, int textHeight) {
        if (this == CROSSHAIR)
            return screenHeight / 2 + BELOW_CROSSHAIR;

        return MARGIN + (int) ((screenHeight - textHeight - 2 * MARGIN) * this.vertical);
    }
}
