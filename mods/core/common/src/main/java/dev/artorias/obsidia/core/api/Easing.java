package dev.artorias.obsidia.core.api;

/**
 * Easing of values that change over time, for poses and animations.
 */
public final class Easing {
    private static final float SQUARE_FACTOR = 3.0F;
    private static final float CUBE_FACTOR = 2.0F;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private Easing() {
    }

    /**
     * Eases a share in and out: it starts and ends slowly and is fastest in the middle.
     *
     * @param share the share, 0 to 1
     * @return the eased share, 0 at 0 and 1 at 1
     */
    public static float smooth(float share) {
        return share * share * (SQUARE_FACTOR - CUBE_FACTOR * share);
    }
}
