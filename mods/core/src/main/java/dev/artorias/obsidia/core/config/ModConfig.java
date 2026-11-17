package dev.artorias.obsidia.core.config;

import net.minecraft.util.Mth;

/**
 * Settings object stored by a {@link ConfigFile}: a plain class whose public fields Gson reads and writes, with field
 * initializers as the defaults, so values missing from the file keep them. Larger settings group their fields in
 * section objects (one per weapon or feature) that implement this interface too.
 */
public interface ModConfig {
    /**
     * Replaces missing sections with defaults and brings every value into its allowed range. Called after reading the
     * file and before the settings are applied.
     */
    void validate();

    /**
     * Clamps a value into a range, replacing NaN and infinities with the default.
     *
     * @param value    value read from the file or the screen
     * @param fallback default used when the value is not a finite number
     * @param min      lowest allowed value
     * @param max      highest allowed value
     * @return the value in range
     */
    static float clamp(float value, float fallback, float min, float max) {
        return Float.isFinite(value) ? Mth.clamp(value, min, max) : fallback;
    }

    /**
     * Clamps a whole number into a range.
     *
     * @param value value read from the file or the screen
     * @param min   lowest allowed value
     * @param max   highest allowed value
     * @return the value in range
     */
    static int clamp(int value, int min, int max) {
        return Mth.clamp(value, min, max);
    }
}
