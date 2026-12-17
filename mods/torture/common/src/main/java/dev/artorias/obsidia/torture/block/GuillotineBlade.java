package dev.artorias.obsidia.torture.block;

import net.minecraft.util.StringRepresentable;

/**
 * Where the blade of a guillotine is. Every client moves it and plays its sounds from this synced state alone.
 */
public enum GuillotineBlade implements StringRepresentable {
    /**
     * Fallen onto the stop beam, the rest pose of the model.
     */
    DOWN("down"),
    /**
     * Being wound up by the winch.
     */
    RAISING("raising"),
    /**
     * Held up by the lever, ready to fall.
     */
    UP("up");

    private final String name;

    /**
     * Creates the state.
     *
     * @param name name in the block state
     */
    GuillotineBlade(String name) {
        this.name = name;
    }

    /**
     * Returns the name used in block states.
     *
     * @return the name
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
