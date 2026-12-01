package dev.artorias.obsidia.core.model;

import net.minecraft.world.phys.AABB;

/**
 * Separating axis tests between an axis-aligned box and an oriented box, the hitboxes of an {@link EntityShape} kept
 * in its flat arrays: centre (three values per box), axes (nine values per box, three unit columns) and half sizes
 * (three values per box), in blocks. Fifteen axes separate two boxes: the three world axes, the three box axes and the
 * nine cross products of one with the other; a cross product of parallel axes is skipped, the face axes cover it.
 * Nothing is allocated.
 */
final class OrientedBoxes {
    /**
     * Depth an entity box may sink into a hitbox without counting as overlapping it, in blocks, so a box resting on a
     * hitbox or sliding along it is not stopped by rounding errors.
     */
    static final double TOUCH = 1.0E-7;

    private static final double INSIDE = 1.0E-6;
    private static final double PARALLEL = 1.0E-10;
    private static final double STILL = 1.0E-12;

    /**
     * Never called: holds static methods only.
     */
    private OrientedBoxes() {
    }

    /**
     * Returns whether an axis-aligned box overlaps an oriented box.
     *
     * @param centers   centres of the oriented boxes
     * @param axes      axes of the oriented boxes
     * @param halfSizes half sizes of the oriented boxes
     * @param index     index of the tested oriented box
     * @param box       the axis-aligned box
     * @return whether the boxes overlap
     */
    static boolean overlaps(double[] centers, double[] axes, double[] halfSizes, int index, AABB box) {
        return sweep(centers, axes, halfSizes, index, box, 0, 0.0, true) == 0.0;
    }

    /**
     * Returns how far an axis-aligned box moves along one world axis before it meets an oriented box, like
     * {@link net.minecraft.world.phys.shapes.VoxelShape#collide}: the whole offset when the path stays clear, when it
     * moves away from the oriented box or when it already overlaps it deeper than {@link #TOUCH} (so a stuck entity can
     * walk out), otherwise the offset up to the contact.
     *
     * @param centers   centres of the oriented boxes
     * @param axes      axes of the oriented boxes
     * @param halfSizes half sizes of the oriented boxes
     * @param index     index of the tested oriented box
     * @param box       the moving axis-aligned box
     * @param axis      world axis of the movement, 0 for X, 1 for Y, 2 for Z
     * @param offset    wanted movement along the axis, in blocks
     * @return the allowed movement along the axis
     */
    static double collide(double[] centers, double[] axes, double[] halfSizes, int index, AABB box, int axis, double offset) {
        return sweep(centers, axes, halfSizes, index, box, axis, offset, false);
    }

    /**
     * Sweeps an axis-aligned box along one world axis against an oriented box over the fifteen separating axes, or
     * tests whether the two overlap where the box stands.
     *
     * @param centers   centres of the oriented boxes
     * @param axes      axes of the oriented boxes
     * @param halfSizes half sizes of the oriented boxes
     * @param index     index of the tested oriented box
     * @param box       the axis-aligned box
     * @param axis      world axis of the movement, 0 for X, 1 for Y, 2 for Z
     * @param offset    wanted movement along the axis, in blocks
     * @param test      true to only test the overlap: the result is then 0 when the boxes overlap and 1 when not
     * @return the allowed movement along the axis, or the overlap test result
     */
    private static double sweep(double[] centers, double[] axes, double[] halfSizes, int index, AABB box, int axis, double offset,
                                boolean test) {
        double sign = offset < 0.0 ? -1.0 : 1.0;
        double distance = Math.abs(offset);
        double halfX = (box.maxX - box.minX) * 0.5;
        double halfY = (box.maxY - box.minY) * 0.5;
        double halfZ = (box.maxZ - box.minZ) * 0.5;
        double dx = centers[index * 3] - (box.minX + halfX);
        double dy = centers[index * 3 + 1] - (box.minY + halfY);
        double dz = centers[index * 3 + 2] - (box.minZ + halfZ);
        double enter = Double.NEGATIVE_INFINITY;
        double exit = Double.POSITIVE_INFINITY;

        for (int candidate = 0; candidate < 15; candidate++) {
            double lx;
            double ly;
            double lz;

            if (candidate < 3) {
                lx = candidate == 0 ? 1.0 : 0.0;
                ly = candidate == 1 ? 1.0 : 0.0;
                lz = candidate == 2 ? 1.0 : 0.0;
            } else if (candidate < 6) {
                int column = index * 9 + (candidate - 3) * 3;

                lx = axes[column];
                ly = axes[column + 1];
                lz = axes[column + 2];
            } else {
                int world = (candidate - 6) / 3;
                int column = index * 9 + (candidate - 6) % 3 * 3;
                double ux = axes[column];
                double uy = axes[column + 1];
                double uz = axes[column + 2];

                lx = world == 0 ? 0.0 : world == 1 ? uz : -uy;
                ly = world == 0 ? -uz : world == 1 ? 0.0 : ux;
                lz = world == 0 ? uy : world == 1 ? -ux : 0.0;

                double length = lx * lx + ly * ly + lz * lz;

                if (length < PARALLEL)
                    continue;

                length = 1.0 / Math.sqrt(length);
                lx *= length;
                ly *= length;
                lz *= length;
            }

            double radius = halfX * Math.abs(lx) + halfY * Math.abs(ly) + halfZ * Math.abs(lz) - TOUCH;

            for (int own = 0; own < 3; own++) {
                int column = index * 9 + own * 3;

                radius += halfSizes[index * 3 + own] * Math.abs(axes[column] * lx + axes[column + 1] * ly + axes[column + 2] * lz);
            }

            double gap = dx * lx + dy * ly + dz * lz;
            double speed = test ? 0.0 : sign * (axis == 0 ? lx : axis == 1 ? ly : lz);

            if (Math.abs(speed) < STILL) {
                if (Math.abs(gap) >= radius)
                    return test ? 1.0 : offset;
            } else {
                double near = (gap - radius) / speed;
                double far = (gap + radius) / speed;

                enter = Math.max(enter, Math.min(near, far));
                exit = Math.min(exit, Math.max(near, far));

                if (enter >= exit)
                    return offset;
            }
        }

        if (test)
            return 0.0;

        if (exit <= TOUCH || enter < -INSIDE || enter >= distance)
            return offset;

        return sign * Math.max(0.0, enter);
    }
}
