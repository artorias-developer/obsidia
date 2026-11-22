package dev.artorias.obsidia.core.model;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Carries an entity standing on a {@link ShapedEntity} along when the shaped entity moves or turns, like a platform:
 * after the entity's own movement {@link #anchor} remembers the solid hitbox under its feet and where the feet stand
 * in that hitbox's frame; before its next movement {@link #carry} moves the entity to where that point went and turns
 * its view by the turn of the hitbox, so it keeps standing on the same spot of a turning cannon instead of sliding off.
 * <p>
 * The entity is moved by whichever side moves it: the client of a player moves the player itself, so the server does
 * no work for players. Both steps cost nothing in a level without shaped entities.
 */
public final class ShapeSupport {
    private static final double PROBE = 0.05;
    private static final double EDGE = 1.0E-7;
    private static final double MAX_CARRY = 1.0;
    private static final double STILL = 1.0E-10;
    private static final float STILL_TURN = 1.0E-4F;

    private final double[] local = new double[3];
    @Nullable
    private ShapedEntity support;
    private int hitbox;
    private double feetX;
    private double feetY;
    private double feetZ;
    private float heading;

    /**
     * Creates the support of one entity; it carries nothing until the first {@link #anchor}.
     */
    public ShapeSupport() {
    }

    /**
     * Moves and turns an entity by what the hitbox it stood on did since {@link #anchor}. Called before the entity's
     * own movement, so the step is drawn interpolated within the tick. The step collides with blocks only; a step
     * longer than a block (a teleported shaped entity) is dropped.
     *
     * @param entity the entity standing on the hitbox
     * @return the yaw in degrees the entity was turned by, 0 if it was not turned
     */
    public float carry(Entity entity) {
        ShapedEntity shaped = this.support;

        this.support = null;

        if (shaped == null || shaped.isRemoved() || shaped.level() != entity.level() || entity.isPassenger())
            return 0.0F;

        EntityShape shape = shaped.getShape();

        if (this.hitbox >= shape.size())
            return 0.0F;

        Vec3 step = new Vec3(shape.toWorld(this.hitbox, this.local, 0) - this.feetX,
                shape.toWorld(this.hitbox, this.local, 1) - this.feetY,
                shape.toWorld(this.hitbox, this.local, 2) - this.feetZ);
        float turn = Mth.wrapDegrees(shape.heading(this.hitbox) - this.heading);
        double length = step.lengthSqr();

        if (length > MAX_CARRY * MAX_CARRY || (length < STILL && Math.abs(turn) < STILL_TURN))
            return 0.0F;

        if (length >= STILL) {
            Vec3 moved = Entity.collideBoundingBox(entity, step, entity.getBoundingBox(), entity.level(), List.of());

            entity.setPos(entity.getX() + moved.x, entity.getY() + moved.y, entity.getZ() + moved.z);
        }

        if (Math.abs(turn) < STILL_TURN)
            return 0.0F;

        entity.setYRot(entity.getYRot() + turn);

        if (entity instanceof LivingEntity living) {
            living.setYHeadRot(living.getYHeadRot() + turn);
            living.yBodyRot += turn;
        }

        return turn;
    }

    /**
     * Remembers the solid hitbox of a shaped entity an entity stands on after its own movement, and where its feet
     * stand in that hitbox's frame. An entity that is not on the ground, rides something or stands on no hitbox is
     * not carried on its next {@link #carry}. Far from every shaped entity only the chunks under the feet are looked
     * up, without building the probe box.
     *
     * @param entity the entity that has just moved
     */
    public void anchor(Entity entity) {
        this.support = null;

        if (!entity.onGround() || entity.isPassenger() || entity.isSpectator())
            return;

        AABB box = entity.getBoundingBox();

        if (!ShapedEntities.mayBeNear(entity.level(), box.minX + EDGE, box.minZ + EDGE, box.maxX - EDGE, box.maxZ - EDGE))
            return;

        AABB feet = new AABB(box.minX + EDGE, box.minY - PROBE, box.minZ + EDGE, box.maxX - EDGE, box.minY, box.maxZ - EDGE);
        List<ShapedEntity> candidates = ShapedEntities.findSolid(entity.level(), entity, feet);

        for (int i = 0; i < candidates.size(); i++) {
            ShapedEntity shaped = candidates.get(i);
            EntityShape shape = shaped.getShape();
            int found = shape.findSolid(feet);

            if (found >= 0) {
                this.support = shaped;
                this.hitbox = found;
                this.feetX = entity.getX();
                this.feetY = box.minY;
                this.feetZ = entity.getZ();
                this.heading = shape.heading(found);
                shape.toLocal(found, this.feetX, this.feetY, this.feetZ, this.local);
                return;
            }
        }
    }
}
