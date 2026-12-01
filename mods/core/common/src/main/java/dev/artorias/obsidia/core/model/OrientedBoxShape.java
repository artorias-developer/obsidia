package dev.artorias.obsidia.core.model;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.ArrayVoxelShape;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;

/**
 * One solid hitbox of an {@link EntityShape} handed to vanilla movement as a collision shape: its bounds are the
 * axis-aligned box around the hitbox (what other code asking for boxes sees), but the movement itself
 * ({@link #collide}) stops at the oriented box, so a turned beam is met along its real slanted faces. It reads the
 * placed hitbox of its shape, so it is valid only during the collision check it was made for.
 */
final class OrientedBoxShape extends ArrayVoxelShape {
    private static final DiscreteVoxelShape FULL = full();

    private final EntityShape shape;
    private final int hitbox;

    /**
     * Creates the collision shape of one placed hitbox.
     *
     * @param shape  the placed hitboxes
     * @param hitbox index of the hitbox
     * @param bounds axis-aligned box around the hitbox
     */
    OrientedBoxShape(EntityShape shape, int hitbox, AABB bounds) {
        super(FULL, new double[]{bounds.minX, bounds.maxX}, new double[]{bounds.minY, bounds.maxY}, new double[]{bounds.minZ, bounds.maxZ});
        this.shape = shape;
        this.hitbox = hitbox;
    }

    /**
     * Creates the one-cell voxel grid shared by every oriented box shape, filled, so its bounds are the coordinates.
     *
     * @return the filled one-cell grid
     */
    private static DiscreteVoxelShape full() {
        BitSetDiscreteVoxelShape full = new BitSetDiscreteVoxelShape(1, 1, 1);

        full.fill(0, 0, 0);

        return full;
    }

    /**
     * Returns how far a box moves along an axis before it meets the oriented hitbox, see
     * {@link OrientedBoxes#collide}.
     *
     * @param axis   axis of the movement
     * @param box    the moving box
     * @param offset wanted movement along the axis, in blocks
     * @return the allowed movement along the axis
     */
    @Override
    public double collide(Direction.Axis axis, AABB box, double offset) {
        return this.shape.collide(this.hitbox, box, axis.ordinal(), offset);
    }
}
