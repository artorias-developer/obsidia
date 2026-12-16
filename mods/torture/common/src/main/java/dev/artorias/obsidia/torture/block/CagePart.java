package dev.artorias.obsidia.torture.block;

import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.Nullable;

/**
 * Part of a cage, one block of its column.
 */
public enum CagePart implements StringRepresentable {
    /**
     * The floor and the walls; it holds the block entity.
     */
    LOWER("lower"),
    /**
     * The walls between the lower and the top part.
     */
    MIDDLE("middle"),
    /**
     * The upper end of the walls, the roof and, when the cage hangs, the end of the chain.
     */
    TOP("top");

    private final String name;

    /**
     * Creates the part.
     *
     * @param name name of the part in the block state
     */
    CagePart(String name) {
        this.name = name;
    }

    /**
     * Returns the part above or below this one.
     *
     * @param above whether to look above
     * @return the neighbouring part, or {@code null} past the ends of the cage
     */
    public @Nullable CagePart getNeighbour(boolean above) {
        return switch (this) {
            case LOWER -> above ? MIDDLE : null;
            case MIDDLE -> above ? TOP : LOWER;
            case TOP -> above ? null : MIDDLE;
        };
    }

    /**
     * Returns the name of the part in the block state.
     *
     * @return the name
     */
    @Override
    public String getSerializedName() {
        return this.name;
    }
}
