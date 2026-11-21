package dev.artorias.obsidia.core.model;

import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Bounding box handed to vanilla's entity ray search in place of a shaped entity's own box (see
 * {@link EntityShape#pickBox()}): it spans all the entity's hitboxes, and its ray and point tests, the only ones that
 * search makes after growing the box, use the oriented hitboxes grown by the same amount. Any other operation gives a
 * plain box of the bounds.
 */
public final class ShapePickBox extends AABB {
    private final EntityShape shape;
    private final double inflate;

    /**
     * Creates the box.
     *
     * @param shape   placed hitboxes of the entity
     * @param inflate how much every hitbox is grown on each side, in blocks
     */
    ShapePickBox(EntityShape shape, double inflate) {
        super(shape.bounds().minX - inflate, shape.bounds().minY - inflate, shape.bounds().minZ - inflate,
                shape.bounds().maxX + inflate, shape.bounds().maxY + inflate, shape.bounds().maxZ + inflate);
        this.shape = shape;
        this.inflate = inflate;
    }

    /**
     * Grows the box and every hitbox it stands for by the same amount.
     *
     * @param amount growth on each side, in blocks
     * @return a pick box of the same hitboxes, grown further
     */
    @Override
    public AABB inflate(double amount) {
        return new ShapePickBox(this.shape, this.inflate + amount);
    }

    /**
     * Finds where a segment enters one of the hitboxes.
     *
     * @param from start of the segment
     * @param to   end of the segment
     * @return the nearest entry point, see {@link EntityShape#clip}
     */
    @Override
    public Optional<Vec3> clip(Vec3 from, Vec3 to) {
        return this.shape.clip(from, to, this.inflate);
    }

    /**
     * Tells whether a point lies inside one of the hitboxes.
     *
     * @param point point to test
     * @return whether a hitbox contains it
     */
    @Override
    public boolean contains(Vec3 point) {
        return this.shape.contains(point.x, point.y, point.z, this.inflate);
    }

    /**
     * Tells whether a point lies inside one of the hitboxes.
     *
     * @param x X of the point
     * @param y Y of the point
     * @param z Z of the point
     * @return whether a hitbox contains it
     */
    @Override
    public boolean contains(double x, double y, double z) {
        return this.shape.contains(x, y, z, this.inflate);
    }
}
