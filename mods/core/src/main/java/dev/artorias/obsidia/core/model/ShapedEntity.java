package dev.artorias.obsidia.core.model;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;

/**
 * Entity whose solid shape follows its model: instead of the single axis-aligned box of vanilla, projectiles, the
 * player's aim and moving entities meet the model's hitboxes ({@link ModelShape}), posed from the entity's synced state
 * the same way on the server and on every client, so every side agrees without any packet. The entity's own bounding
 * box stays as it is and is still used for its own movement; it no longer stops other entities
 * ({@link #canBeCollidedWith()}), its solid hitboxes do (see {@link ShapedEntities}).
 * <p>
 * The pose is described by a few numbers ({@link #writePoseKey}); the hitboxes are posed again only when one of them
 * changes, and placed again only when the pose, the position or the yaw changes, when {@link #getShape()} is next
 * asked for. An entity standing still costs nothing.
 */
public abstract class ShapedEntity extends Entity {
    @Nullable
    private ModelPose pose;
    @Nullable
    private EntityShape shape;
    private float[] poseKey = new float[0];
    private float[] placedPoseKey = new float[0];
    private boolean posed;
    private double placedX;
    private double placedY;
    private double placedZ;
    private float placedYaw;

    /**
     * Creates the entity.
     *
     * @param type  entity type
     * @param level level the entity exists in
     */
    protected ShapedEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    /**
     * Returns the hitboxes of the entity's model, one shared instance per entity type.
     *
     * @return the model shape
     */
    public abstract ModelShape getModelShape();

    /**
     * Returns how many numbers describe the pose, see {@link #writePoseKey}.
     *
     * @return length of the pose key, the same for the whole life of the entity
     */
    protected abstract int getPoseKeySize();

    /**
     * Writes the numbers the pose depends on, apart from the position and the yaw (e.g. the aim and the progress of
     * an animation). The pose is computed again whenever one of them changes.
     *
     * @param key array of {@link #getPoseKeySize()} numbers to fill
     */
    protected abstract void writePoseKey(float[] key);

    /**
     * Poses the model for the current state, from the numbers written by {@link #writePoseKey}.
     *
     * @param pose pose of the model, already reset to the rest pose; {@link ModelPose#compute()} is called afterwards
     */
    protected abstract void poseModel(ModelPose pose);

    /**
     * Returns the entity's hitboxes placed for its current state, posing and placing them again first when the state
     * changed since the last call.
     *
     * @return the placed hitboxes
     */
    public EntityShape getShape() {
        if (this.shape == null) {
            ModelShape model = getModelShape();

            this.pose = new ModelPose(model.skeleton());
            this.shape = new EntityShape(model);
            this.poseKey = new float[getPoseKeySize()];
            this.placedPoseKey = new float[this.poseKey.length];
        }

        writePoseKey(this.poseKey);

        boolean repose = !this.posed || !Arrays.equals(this.poseKey, this.placedPoseKey);

        if (repose) {
            this.pose.reset();
            poseModel(this.pose);
            this.pose.compute();
            System.arraycopy(this.poseKey, 0, this.placedPoseKey, 0, this.poseKey.length);
        }

        if (repose || getX() != this.placedX || getY() != this.placedY || getZ() != this.placedZ || getYRot() != this.placedYaw) {
            this.shape.update(this.pose, getX(), getY(), getZ(), getYRot());
            this.placedX = getX();
            this.placedY = getY();
            this.placedZ = getZ();
            this.placedYaw = getYRot();
            this.posed = true;
        }

        return this.shape;
    }

    /**
     * The entity's own box stops nothing: other entities collide with its solid hitboxes instead, added by
     * {@link ShapedEntities#withCollisions}.
     *
     * @return always {@code false}
     */
    @Override
    public final boolean canBeCollidedWith() {
        return false;
    }
}
