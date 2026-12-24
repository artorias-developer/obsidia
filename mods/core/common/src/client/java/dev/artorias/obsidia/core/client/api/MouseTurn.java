package dev.artorias.obsidia.core.client.api;

import net.minecraft.client.Options;

/**
 * How far the mouse turns things on screens that hide the cursor, the same way it turns the view: vanilla's formula
 * of {@code MouseHandler.turnPlayer}, so a pointer or a pick follows the mouse at the speed the player is used to.
 */
public final class MouseTurn {
    private static final double SENSITIVITY_SCALE = 0.6;
    private static final double SENSITIVITY_BASE = 0.2;
    private static final double TURN_SCALE = 8.0;

    /**
     * Prevents instantiation; the class only holds a static formula.
     */
    private MouseTurn() {
    }

    /**
     * Returns how many steps one pixel of mouse movement turns, by the player's mouse sensitivity; vanilla turns the
     * view by 0.15 degrees per step.
     *
     * @param options the client's options
     * @return steps per pixel of mouse movement
     */
    public static double stepsPerPixel(Options options) {
        double sensitivity = options.sensitivity().get() * SENSITIVITY_SCALE + SENSITIVITY_BASE;

        return sensitivity * sensitivity * sensitivity * TURN_SCALE;
    }
}
