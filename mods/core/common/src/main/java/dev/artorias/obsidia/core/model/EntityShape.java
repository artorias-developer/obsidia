package dev.artorias.obsidia.core.model;

import dev.artorias.obsidia.core.api.ModelUnits;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The hitboxes of one entity placed in the world: oriented boxes posed by the entity's {@link ModelPose} and turned by
 * its yaw like the renderer turns the model (180 degrees minus the yaw around Y, the model facing -Z). Projectiles
 * and the player's aim are tested against the oriented boxes themselves ({@link #clip}, {@link #contains}), and so is
 * the movement of entities: every solid hitbox touching the checked area is handed to vanilla movement as one
 * {@link OrientedBoxShape}, which stops the moving box at the hitbox's real slanted faces. The placed boxes are
 * recomputed only by {@link #update}, when the pose or the place changes; the collision shapes are not kept, they
 * are made by {@link #collectCollisions} for the hitboxes touching the checked area only, so an update allocates
 * nothing per hitbox and a check far from the hitboxes costs one box test.
 */
public final class EntityShape {
    private static final float HALF_TURN_DEGREES = 180.0F;
    private static final float QUARTER_TURN_DEGREES = 90.0F;
    private static final double PARALLEL = 1.0E-12;

    private final ModelShape model;
    private final double[] centers;
    private final double[] axes;
    private final double[] halfSizes;
    private final double[] extents;
    private final Vector3f scratch = new Vector3f();
    private final Matrix4f world = new Matrix4f();
    private final Matrix4f turn = new Matrix4f();
    private AABB bounds = new AABB(0.0, 0.0, 0.0, 0.0, 0.0, 0.0);
    @Nullable
    private ShapePickBox pickBox;

    /**
     * Creates the shape of one entity; it is empty until the first {@link #update}.
     *
     * @param model hitboxes of the entity's model
     */
    public EntityShape(ModelShape model) {
        this.model = model;
        this.centers = new double[model.size() * 3];
        this.axes = new double[model.size() * 9];
        this.halfSizes = new double[model.size() * 3];
        this.extents = new double[model.size() * 3];
    }

    /**
     * Places the hitboxes for a pose and an entity position.
     *
     * @param pose computed pose of the entity's model
     * @param x    X of the entity position
     * @param y    Y of the entity position
     * @param z    Z of the entity position
     * @param yaw  entity yaw, in degrees
     */
    public void update(ModelPose pose, double x, double y, double z, float yaw) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double maxZ = Double.NEGATIVE_INFINITY;
        double scale = 1.0 / ModelUnits.PIXELS_PER_BLOCK;

        this.pickBox = null;
        this.turn.rotationY((HALF_TURN_DEGREES - yaw) * Mth.DEG_TO_RAD);

        for (int i = 0; i < this.model.size(); i++) {
            this.world.set(this.turn).mul(pose.transform(this.model.bone(i)));

            if (this.model.placement(i) != null)
                this.world.mul(this.model.placement(i));

            this.world.transformPosition(this.model.center(i, 0), this.model.center(i, 1), this.model.center(i, 2), this.scratch);
            this.centers[i * 3] = x + this.scratch.x * scale;
            this.centers[i * 3 + 1] = y + this.scratch.y * scale;
            this.centers[i * 3 + 2] = z + this.scratch.z * scale;

            for (int axis = 0; axis < 3; axis++) {
                this.world.getColumn(axis, this.scratch).normalize();
                this.axes[i * 9 + axis * 3] = this.scratch.x;
                this.axes[i * 9 + axis * 3 + 1] = this.scratch.y;
                this.axes[i * 9 + axis * 3 + 2] = this.scratch.z;
                this.halfSizes[i * 3 + axis] = this.model.halfSize(i, axis) * scale;
            }

            double extentX = extent(i, 0);
            double extentY = extent(i, 1);
            double extentZ = extent(i, 2);

            this.extents[i * 3] = extentX;
            this.extents[i * 3 + 1] = extentY;
            this.extents[i * 3 + 2] = extentZ;

            minX = Math.min(minX, this.centers[i * 3] - extentX);
            minY = Math.min(minY, this.centers[i * 3 + 1] - extentY);
            minZ = Math.min(minZ, this.centers[i * 3 + 2] - extentZ);
            maxX = Math.max(maxX, this.centers[i * 3] + extentX);
            maxY = Math.max(maxY, this.centers[i * 3 + 1] + extentY);
            maxZ = Math.max(maxZ, this.centers[i * 3 + 2] + extentZ);
        }

        this.bounds = this.model.size() == 0 ? new AABB(x, y, z, x, y, z) : new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /**
     * Computes how far a hitbox reaches from its centre along a world axis.
     *
     * @param hitbox index of the hitbox
     * @param world  0 for X, 1 for Y, 2 for Z
     * @return half the size of the axis-aligned box around the hitbox along that axis, in blocks
     */
    private double extent(int hitbox, int world) {
        double extent = 0.0;

        for (int axis = 0; axis < 3; axis++) {
            extent += this.halfSizes[hitbox * 3 + axis] * Math.abs(this.axes[hitbox * 9 + axis * 3 + world]);
        }

        return extent;
    }

    /**
     * Returns the box around all hitboxes.
     *
     * @return the axis-aligned box around every hitbox, in world coordinates
     */
    public AABB bounds() {
        return this.bounds;
    }

    /**
     * Returns the box that stands for the hitboxes where vanilla looks for the entity a ray hits (projectiles and
     * the player's aim): its bounds are {@link #bounds()}, but its ray and point tests use the oriented hitboxes.
     *
     * @return the pick box, created once per {@link #update}
     */
    public AABB pickBox() {
        if (this.pickBox == null)
            this.pickBox = new ShapePickBox(this, 0.0);

        return this.pickBox;
    }

    /**
     * Adds the collision shapes of the solid hitboxes that touch an area, one {@link OrientedBoxShape} per hitbox. The
     * original list is never changed: while the shapes are still that list, a copy of it is made on the first added
     * shape only, so a check that touches no hitbox allocates nothing.
     *
     * @param area     area of the movement being checked
     * @param shapes   collision shapes found so far: the original list or a copy already made from it
     * @param original list that must not be changed, possibly immutable
     * @return the shapes with the touching hitboxes added, or {@code shapes} itself when none touches the area
     */
    public List<VoxelShape> collectCollisions(AABB area, List<VoxelShape> shapes, List<VoxelShape> original) {
        if (!this.bounds.intersects(area))
            return shapes;

        List<VoxelShape> result = shapes;

        for (int i = 0; i < this.model.size(); i++) {
            double x = this.centers[i * 3];
            double y = this.centers[i * 3 + 1];
            double z = this.centers[i * 3 + 2];
            double extentX = this.extents[i * 3];
            double extentY = this.extents[i * 3 + 1];
            double extentZ = this.extents[i * 3 + 2];

            if (this.model.solid(i) && area.intersects(x - extentX, y - extentY, z - extentZ, x + extentX, y + extentY, z + extentZ)
                    && OrientedBoxes.overlaps(this.centers, this.axes, this.halfSizes, i, area)) {
                if (result == original)
                    result = new ArrayList<>(original);

                result.add(new OrientedBoxShape(this, i, new AABB(x - extentX, y - extentY, z - extentZ, x + extentX, y + extentY, z + extentZ)));
            }
        }

        return result;
    }

    /**
     * Returns how far an axis-aligned box moves along one world axis before it meets a placed hitbox, see
     * {@link OrientedBoxes#collide}.
     *
     * @param hitbox index of the hitbox
     * @param box    the moving box
     * @param axis   world axis of the movement, 0 for X, 1 for Y, 2 for Z
     * @param offset wanted movement along the axis, in blocks
     * @return the allowed movement along the axis
     */
    double collide(int hitbox, AABB box, int axis, double offset) {
        return OrientedBoxes.collide(this.centers, this.axes, this.halfSizes, hitbox, box, axis, offset);
    }

    /**
     * Finds a solid hitbox that overlaps an area, e.g. the one an entity stands on, testing the same oriented boxes
     * entities collide with.
     *
     * @param area area to test, e.g. a thin slab under an entity's feet
     * @return index of the first such hitbox, or -1 when none touches the area
     */
    public int findSolid(AABB area) {
        if (!this.bounds.intersects(area))
            return -1;

        for (int i = 0; i < this.model.size(); i++) {
            double x = this.centers[i * 3];
            double y = this.centers[i * 3 + 1];
            double z = this.centers[i * 3 + 2];
            double extentX = this.extents[i * 3];
            double extentY = this.extents[i * 3 + 1];
            double extentZ = this.extents[i * 3 + 2];

            if (this.model.solid(i) && area.intersects(x - extentX, y - extentY, z - extentZ, x + extentX, y + extentY, z + extentZ)
                    && OrientedBoxes.overlaps(this.centers, this.axes, this.halfSizes, i, area))
                return i;
        }

        return -1;
    }

    /**
     * Writes a world point in the frame of a placed hitbox: its offset from the hitbox centre along each of the
     * hitbox's own axes.
     *
     * @param hitbox index of the hitbox
     * @param x      X of the point
     * @param y      Y of the point
     * @param z      Z of the point
     * @param local  array of three numbers the offsets are written to, in blocks
     */
    public void toLocal(int hitbox, double x, double y, double z, double[] local) {
        double dx = x - this.centers[hitbox * 3];
        double dy = y - this.centers[hitbox * 3 + 1];
        double dz = z - this.centers[hitbox * 3 + 2];

        for (int axis = 0; axis < 3; axis++) {
            local[axis] = dx * this.axes[hitbox * 9 + axis * 3] + dy * this.axes[hitbox * 9 + axis * 3 + 1] + dz * this.axes[hitbox * 9 + axis * 3 + 2];
        }
    }

    /**
     * Returns one world coordinate of a point given in the frame of a placed hitbox, see {@link #toLocal}.
     *
     * @param hitbox index of the hitbox
     * @param local  offsets of the point from the hitbox centre along the hitbox's own axes, in blocks
     * @param world  0 for X, 1 for Y, 2 for Z
     * @return the world coordinate of the point
     */
    public double toWorld(int hitbox, double[] local, int world) {
        double value = this.centers[hitbox * 3 + world];

        for (int axis = 0; axis < 3; axis++) {
            value += local[axis] * this.axes[hitbox * 9 + axis * 3 + world];
        }

        return value;
    }

    /**
     * Returns the direction a placed hitbox faces on the ground plane: the heading of whichever of its own X and Z
     * axes lies flatter, so a tilted hitbox still gives the turn around the vertical axis.
     *
     * @param hitbox index of the hitbox
     * @return the heading in degrees, comparable only with other headings of the same hitbox
     */
    public float heading(int hitbox) {
        int axis = Math.abs(this.axes[hitbox * 9 + 1]) <= Math.abs(this.axes[hitbox * 9 + 7]) ? 0 : 2;
        double x = this.axes[hitbox * 9 + axis * 3];
        double z = this.axes[hitbox * 9 + axis * 3 + 2];

        return (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - axis * QUARTER_TURN_DEGREES;
    }

    /**
     * Finds where a segment first enters a hitbox, like {@link AABB#clip} does for one box: a segment starting inside
     * a hitbox does not enter that one.
     *
     * @param from    start of the segment
     * @param to      end of the segment
     * @param inflate how much every hitbox is grown on each side, in blocks
     * @return the nearest entry point, or empty when the segment enters no hitbox
     */
    public Optional<Vec3> clip(Vec3 from, Vec3 to, double inflate) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;
        double nearest = Double.POSITIVE_INFINITY;

        for (int i = 0; i < this.model.size(); i++) {
            double enter = Double.NEGATIVE_INFINITY;
            double exit = Double.POSITIVE_INFINITY;
            boolean missed = false;

            for (int axis = 0; axis < 3 && !missed; axis++) {
                double ax = this.axes[i * 9 + axis * 3];
                double ay = this.axes[i * 9 + axis * 3 + 1];
                double az = this.axes[i * 9 + axis * 3 + 2];
                double start = (from.x - this.centers[i * 3]) * ax + (from.y - this.centers[i * 3 + 1]) * ay + (from.z - this.centers[i * 3 + 2]) * az;
                double speed = dx * ax + dy * ay + dz * az;
                double half = this.halfSizes[i * 3 + axis] + inflate;

                if (Math.abs(speed) < PARALLEL) {
                    missed = Math.abs(start) > half;
                } else {
                    double near = (-half - start) / speed;
                    double far = (half - start) / speed;

                    enter = Math.max(enter, Math.min(near, far));
                    exit = Math.min(exit, Math.max(near, far));
                    missed = enter > exit;
                }
            }

            if (!missed && enter >= 0.0 && enter <= 1.0 && enter < nearest)
                nearest = enter;
        }

        if (nearest == Double.POSITIVE_INFINITY)
            return Optional.empty();

        return Optional.of(new Vec3(from.x + dx * nearest, from.y + dy * nearest, from.z + dz * nearest));
    }

    /**
     * Tells whether a segment passes through a solid hitbox anywhere along its length, also when it starts or ends
     * inside one, e.g. to find whether a part of the model stands between two points.
     *
     * @param from start of the segment
     * @param to   end of the segment
     * @return whether some solid hitbox meets the segment
     */
    public boolean crossesSolid(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double dz = to.z - from.z;

        for (int i = 0; i < this.model.size(); i++) {
            if (!this.model.solid(i))
                continue;

            double enter = 0.0;
            double exit = 1.0;

            for (int axis = 0; axis < 3 && enter <= exit; axis++) {
                double ax = this.axes[i * 9 + axis * 3];
                double ay = this.axes[i * 9 + axis * 3 + 1];
                double az = this.axes[i * 9 + axis * 3 + 2];
                double start = (from.x - this.centers[i * 3]) * ax + (from.y - this.centers[i * 3 + 1]) * ay + (from.z - this.centers[i * 3 + 2]) * az;
                double speed = dx * ax + dy * ay + dz * az;
                double half = this.halfSizes[i * 3 + axis];

                if (Math.abs(speed) < PARALLEL) {
                    if (Math.abs(start) > half)
                        exit = -1.0;
                } else {
                    double near = (-half - start) / speed;
                    double far = (half - start) / speed;

                    enter = Math.max(enter, Math.min(near, far));
                    exit = Math.min(exit, Math.max(near, far));
                }
            }

            if (enter <= exit)
                return true;
        }

        return false;
    }

    /**
     * Tells whether a point lies inside a hitbox.
     *
     * @param x       X of the point
     * @param y       Y of the point
     * @param z       Z of the point
     * @param inflate how much every hitbox is grown on each side, in blocks
     * @return whether some hitbox contains the point
     */
    public boolean contains(double x, double y, double z, double inflate) {
        for (int i = 0; i < this.model.size(); i++) {
            boolean inside = true;

            for (int axis = 0; axis < 3 && inside; axis++) {
                double along = (x - this.centers[i * 3]) * this.axes[i * 9 + axis * 3]
                        + (y - this.centers[i * 3 + 1]) * this.axes[i * 9 + axis * 3 + 1]
                        + (z - this.centers[i * 3 + 2]) * this.axes[i * 9 + axis * 3 + 2];

                inside = Math.abs(along) <= this.halfSizes[i * 3 + axis] + inflate;
            }

            if (inside)
                return true;
        }

        return false;
    }

    /**
     * Returns the number of hitboxes.
     *
     * @return number of hitboxes
     */
    public int size() {
        return this.model.size();
    }

    /**
     * Returns one coordinate of a corner of a placed hitbox.
     *
     * @param hitbox index of the hitbox
     * @param corner corner index, 0 to 7, one bit per box axis for its high side
     * @param world  0 for X, 1 for Y, 2 for Z
     * @return the world coordinate of the corner
     */
    public double corner(int hitbox, int corner, int world) {
        double value = this.centers[hitbox * 3 + world];

        for (int axis = 0; axis < 3; axis++) {
            double half = this.halfSizes[hitbox * 3 + axis];

            value += ((corner >> axis & 1) == 0 ? -half : half) * this.axes[hitbox * 9 + axis * 3 + world];
        }

        return value;
    }
}
