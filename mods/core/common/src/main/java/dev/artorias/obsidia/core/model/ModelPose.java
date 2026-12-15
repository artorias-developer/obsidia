package dev.artorias.obsidia.core.model;

import org.joml.Matrix4f;

/**
 * Pose of one model: the rotation and offset of every bone, and the transforms they give, computed the way the
 * renderer draws the bones (offset, pivot, rotation around Z, Y and X, back from the pivot, each bone inside its
 * parent). Positions are in model pixels in the model's own frame (see {@link ModelSkeleton}). The arrays and
 * matrices are allocated once, so posing allocates nothing.
 */
public final class ModelPose {
    private final ModelSkeleton skeleton;
    private final float[] rotations;
    private final float[] offsets;
    private final Matrix4f[] transforms;

    /**
     * Creates a pose of the model in its rest pose; the transforms are valid after the first {@link #compute()}.
     *
     * @param skeleton bones of the model
     */
    public ModelPose(ModelSkeleton skeleton) {
        this.skeleton = skeleton;
        this.rotations = new float[skeleton.size() * 3];
        this.offsets = new float[skeleton.size() * 3];
        this.transforms = new Matrix4f[skeleton.size()];

        for (int i = 0; i < this.transforms.length; i++) {
            this.transforms[i] = new Matrix4f();
        }

        reset();
    }

    /**
     * Returns the bones this pose belongs to.
     *
     * @return skeleton of the posed model
     */
    public ModelSkeleton skeleton() {
        return this.skeleton;
    }

    /**
     * Puts every bone back into its rest pose: its rest rotation, no offset.
     */
    public void reset() {
        for (int i = 0; i < this.skeleton.size(); i++) {
            for (int axis = 0; axis < 3; axis++) {
                this.rotations[i * 3 + axis] = this.skeleton.restRotation(i, axis);
                this.offsets[i * 3 + axis] = 0.0F;
            }
        }
    }

    /**
     * Turns a bone further, on top of its current rotation, as animations do.
     *
     * @param bone index of the bone, see {@link ModelSkeleton#indexOf}; a negative index is ignored
     * @param x    added rotation around X, in radians
     * @param y    added rotation around Y, in radians
     * @param z    added rotation around Z, in radians
     */
    public void rotate(int bone, float x, float y, float z) {
        if (bone < 0)
            return;

        this.rotations[bone * 3] += x;
        this.rotations[bone * 3 + 1] += y;
        this.rotations[bone * 3 + 2] += z;
    }

    /**
     * Returns the current angle of a bone around one axis, not limited to one turn.
     *
     * @param bone index of the bone
     * @param axis 0 for X, 1 for Y, 2 for Z
     * @return the angle, in radians
     */
    public float rotation(int bone, int axis) {
        return this.rotations[bone * 3 + axis];
    }

    /**
     * Moves a bone further, on top of its current offset, as animations do.
     *
     * @param bone index of the bone, see {@link ModelSkeleton#indexOf}; a negative index is ignored
     * @param x    added offset along X, in model pixels
     * @param y    added offset along Y, in model pixels
     * @param z    added offset along Z, in model pixels
     */
    public void move(int bone, float x, float y, float z) {
        if (bone < 0)
            return;

        this.offsets[bone * 3] += x;
        this.offsets[bone * 3 + 1] += y;
        this.offsets[bone * 3 + 2] += z;
    }

    /**
     * Computes the transform of every bone from the current rotations and offsets, parents first.
     */
    public void compute() {
        for (int i = 0; i < this.transforms.length; i++) {
            int parent = this.skeleton.parent(i);
            Matrix4f transform = this.transforms[i];
            float pivotX = this.skeleton.pivot(i, 0);
            float pivotY = this.skeleton.pivot(i, 1);
            float pivotZ = this.skeleton.pivot(i, 2);

            if (parent < 0)
                transform.identity();
            else
                transform.set(this.transforms[parent]);

            transform.translate(this.offsets[i * 3] + pivotX, this.offsets[i * 3 + 1] + pivotY, this.offsets[i * 3 + 2] + pivotZ)
                    .rotateZYX(this.rotations[i * 3 + 2], this.rotations[i * 3 + 1], this.rotations[i * 3])
                    .translate(-pivotX, -pivotY, -pivotZ);
        }
    }

    /**
     * Returns the transform of a bone computed by the last {@link #compute()}: it maps a point of the model in its
     * rest pose to where the bone carries it, in model pixels.
     *
     * @param bone index of the bone
     * @return the bone's transform, owned by this pose and changed by the next {@link #compute()}
     */
    public Matrix4f transform(int bone) {
        return this.transforms[bone];
    }
}
