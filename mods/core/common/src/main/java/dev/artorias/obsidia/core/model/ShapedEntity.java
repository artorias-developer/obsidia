package dev.artorias.obsidia.core.model;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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
 * <p>
 * While loaded, the entity marks in its level ({@link ShapedEntityLevel}) every chunk its reach (a square of
 * {@link ModelShape#reach()} around its position) touches, so entities elsewhere skip looking for shaped entities. The
 * marks move with the entity only when it crosses into other chunks, checked in {@link #setPos}.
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
    @Nullable
    private AABB cullingSource;
    @Nullable
    private AABB cullingBox;
    @Nullable
    private Long2IntOpenHashMap markedChunks;
    private int markedMinX;
    private int markedMinZ;
    private int markedMaxX;
    private int markedMaxZ;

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
     * Moves the entity like vanilla and, while it marks chunks of its level, moves the marks along when its reach now
     * touches other chunks. Every movement, teleport and client interpolation ends here. Not marking during the
     * constructor, when the entity is not loaded yet.
     *
     * @param x new X
     * @param y new Y
     * @param z new Z
     */
    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);

        if (this.markedChunks == null)
            return;

        double reach = getModelShape().reach();
        int minX = SectionPos.blockToSectionCoord(Mth.floor(x - reach));
        int minZ = SectionPos.blockToSectionCoord(Mth.floor(z - reach));
        int maxX = SectionPos.blockToSectionCoord(Mth.floor(x + reach));
        int maxZ = SectionPos.blockToSectionCoord(Mth.floor(z + reach));

        if (minX == this.markedMinX && minZ == this.markedMinZ && maxX == this.markedMaxX && maxZ == this.markedMaxZ)
            return;

        addMarks(this.markedChunks, -1);
        this.markedMinX = minX;
        this.markedMinZ = minZ;
        this.markedMaxX = maxX;
        this.markedMaxZ = maxZ;
        addMarks(this.markedChunks, 1);
    }

    /**
     * Starts marking the chunks the entity's reach touches. Called when the entity is loaded into a level.
     *
     * @param chunks marked chunks of the level the entity joined
     */
    void markChunks(Long2IntOpenHashMap chunks) {
        if (this.markedChunks != null)
            return;

        double reach = getModelShape().reach();

        this.markedChunks = chunks;
        this.markedMinX = SectionPos.blockToSectionCoord(Mth.floor(getX() - reach));
        this.markedMinZ = SectionPos.blockToSectionCoord(Mth.floor(getZ() - reach));
        this.markedMaxX = SectionPos.blockToSectionCoord(Mth.floor(getX() + reach));
        this.markedMaxZ = SectionPos.blockToSectionCoord(Mth.floor(getZ() + reach));
        addMarks(chunks, 1);
    }

    /**
     * Removes the entity's marks from the level it marked. Called when the entity is unloaded; the marks are removed
     * from the map they were added to, whatever level the entity is in by then.
     */
    void unmarkChunks() {
        if (this.markedChunks == null)
            return;

        addMarks(this.markedChunks, -1);
        this.markedChunks = null;
    }

    /**
     * Adds a mark to, or removes one from, every chunk of the marked range; a chunk left with no mark leaves the map.
     *
     * @param chunks marked chunks of the level
     * @param delta  1 to add a mark, -1 to remove one
     */
    private void addMarks(Long2IntOpenHashMap chunks, int delta) {
        for (int chunkX = this.markedMinX; chunkX <= this.markedMaxX; chunkX++) {
            for (int chunkZ = this.markedMinZ; chunkZ <= this.markedMaxZ; chunkZ++) {
                long key = ChunkPos.asLong(chunkX, chunkZ);

                if (chunks.addTo(key, delta) + delta <= 0)
                    chunks.remove(key);
            }
        }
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
     * Returns the box clients test against the view (and Sodium against the visible sections) to decide whether to
     * draw the entity. The model reaches out of the own box like its hitboxes (a turned turret, a raised arm), so a
     * weapon whose own box left the screen vanished while its ends were still in view; this box spans the model's
     * {@link ModelShape#reach() reach} around the position in every direction, which also covers every yaw and
     * animation. It is built again only when the own box was replaced, i.e. when the entity moved.
     *
     * @return the box around everything the model can cover
     */
    @Override
    public AABB getBoundingBoxForCulling() {
        AABB own = getBoundingBox();

        if (own != this.cullingSource || this.cullingBox == null) {
            double reach = getModelShape().reach();

            this.cullingSource = own;
            this.cullingBox = new AABB(getX() - reach, getY() - reach, getZ() - reach, getX() + reach, getY() + reach, getZ() + reach);
        }

        return this.cullingBox;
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
