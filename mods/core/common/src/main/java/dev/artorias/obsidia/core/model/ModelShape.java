package dev.artorias.obsidia.core.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.artorias.obsidia.core.api.ModelUnits;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

import java.util.Map;

/**
 * Everything the server and the client need to know about the solid shape of one model: its bones
 * ({@link ModelSkeleton}), its animations ({@link ModelAnimation}) and its hitboxes. A hitbox is a box that belongs to
 * a bone and moves with it: it is written in the bone's frame before any rotation (the frame cubes are written in, in
 * Blockbench) and carried by the bone's transform, so it turns with the bone. A hitbox may also be turned on its own
 * like a cube ({@code rotation} in degrees around {@code origin}, Euler angles applied Z, Y, X, as Blockbench stores
 * them), so a slanted beam is one box lying along it. Every hitbox is hit by projectiles and aimed at by players; the
 * ones marked as solid also stop entities.
 * <p>
 * The files are, below the assets of the mod: {@code geo/entity/<name>.geo.json},
 * {@code animations/entity/<name>.animation.json} (optional) and {@code hitboxes/entity/<name>.json}, the last one
 * exported from the AzureLib rig of the Blockbench project. One shape is loaded per entity type and shared by all its
 * entities.
 */
public final class ModelShape {
    private static final double REACH_MARGIN = 0.5;

    private final ModelSkeleton skeleton;
    private final Map<String, ModelAnimation> animations;
    private final int[] bones;
    private final float[] centers;
    private final float[] halfSizes;
    private final Matrix4fc[] placements;
    private final boolean[] solid;
    private final double reach;

    /**
     * Creates the shape.
     *
     * @param skeleton   bones of the model
     * @param animations animations of the model by name
     * @param bones      bone index of each hitbox
     * @param centers    centre of each hitbox in its bone's frame, three values per hitbox, in model pixels
     * @param halfSizes  half size of each hitbox, three values per hitbox, in model pixels
     * @param placements own turn of each hitbox in its bone's frame, null for a hitbox that is not turned
     * @param solid      whether each hitbox also stops entities
     */
    private ModelShape(ModelSkeleton skeleton, Map<String, ModelAnimation> animations, int[] bones, float[] centers, float[] halfSizes,
                       Matrix4fc[] placements, boolean[] solid) {
        this.skeleton = skeleton;
        this.animations = animations;
        this.bones = bones;
        this.centers = centers;
        this.halfSizes = halfSizes;
        this.placements = placements;
        this.solid = solid;
        this.reach = computeReach();
    }

    /**
     * Loads the shape of a model.
     *
     * @param modId mod that owns the model files
     * @param name  asset name of the model
     * @return the loaded shape
     * @throws IllegalStateException when a file is missing or broken, or a hitbox names a missing bone
     */
    public static ModelShape load(String modId, String name) {
        ModelSkeleton skeleton = ModelSkeleton.load(ResourceLocation.fromNamespaceAndPath(modId, "geo/entity/" + name + ".geo.json"));
        Map<String, ModelAnimation> animations = ModelAnimation.load(
                ResourceLocation.fromNamespaceAndPath(modId, "animations/entity/" + name + ".animation.json"), skeleton);
        ResourceLocation hitboxFile = ResourceLocation.fromNamespaceAndPath(modId, "hitboxes/entity/" + name + ".json");
        JsonArray hitboxes = ModelResources.readAsset(hitboxFile).getAsJsonArray("hitboxes");
        int count = hitboxes.size();
        int[] bones = new int[count];
        float[] centers = new float[count * 3];
        float[] halfSizes = new float[count * 3];
        Matrix4fc[] placements = new Matrix4fc[count];
        boolean[] solid = new boolean[count];

        for (int i = 0; i < count; i++) {
            JsonObject hitbox = hitboxes.get(i).getAsJsonObject();
            String bone = hitbox.get("bone").getAsString();
            JsonArray center = hitbox.getAsJsonArray("center");
            JsonArray size = hitbox.getAsJsonArray("size");

            bones[i] = skeleton.indexOf(bone);

            if (bones[i] < 0)
                throw new IllegalStateException("Hitbox of " + hitboxFile + " names the missing bone " + bone);

            for (int axis = 0; axis < 3; axis++) {
                centers[i * 3 + axis] = center.get(axis).getAsFloat();
                halfSizes[i * 3 + axis] = size.get(axis).getAsFloat() * 0.5F;
            }

            placements[i] = placement(hitbox.getAsJsonArray("rotation"), hitbox.getAsJsonArray("origin"));

            JsonElement solidFlag = hitbox.get("solid");

            solid[i] = solidFlag == null || solidFlag.getAsBoolean();
        }

        return new ModelShape(skeleton, Map.copyOf(animations), bones, centers, halfSizes, placements, solid);
    }

    /**
     * Builds the own turn of a hitbox in its bone's frame, like Blockbench turns a cube: around the origin by Euler
     * angles applied Z, Y, X.
     *
     * @param rotation angles around X, Y and Z in degrees, or null
     * @param origin   point the hitbox turns around in the bone's frame, in model pixels, or null for the bone's origin
     * @return the turn, or null when the hitbox is not turned
     */
    @Nullable
    private static Matrix4fc placement(@Nullable JsonArray rotation, @Nullable JsonArray origin) {
        if (rotation == null)
            return null;

        float x = rotation.get(0).getAsFloat() * Mth.DEG_TO_RAD;
        float y = rotation.get(1).getAsFloat() * Mth.DEG_TO_RAD;
        float z = rotation.get(2).getAsFloat() * Mth.DEG_TO_RAD;

        if (x == 0.0F && y == 0.0F && z == 0.0F)
            return null;

        float originX = origin == null ? 0.0F : origin.get(0).getAsFloat();
        float originY = origin == null ? 0.0F : origin.get(1).getAsFloat();
        float originZ = origin == null ? 0.0F : origin.get(2).getAsFloat();

        return new Matrix4f().translate(originX, originY, originZ).rotateZYX(z, y, x).translate(-originX, -originY, -originZ);
    }

    /**
     * Computes how far from the entity position a hitbox can reach: the farthest hitbox corner in the rest pose and
     * at every tick of every animation, plus a margin for the turning bones.
     *
     * @return the reach, in blocks
     */
    private double computeReach() {
        ModelPose pose = new ModelPose(this.skeleton);
        double farthest = farthestCorner(pose);

        for (ModelAnimation animation : this.animations.values()) {
            for (float tick = 0.0F; tick <= animation.lengthTicks(); tick++) {
                pose.reset();
                animation.apply(pose, tick);
                farthest = Math.max(farthest, farthestCorner(pose));
            }
        }

        return farthest / ModelUnits.PIXELS_PER_BLOCK + REACH_MARGIN;
    }

    /**
     * Finds the hitbox corner farthest from the model origin in a pose.
     *
     * @param pose pose to measure, computed by this method
     * @return the distance of the farthest corner, in model pixels
     */
    private double farthestCorner(ModelPose pose) {
        Vector3f corner = new Vector3f();
        Matrix4f placed = new Matrix4f();
        double farthest = 0.0;

        pose.compute();

        for (int i = 0; i < this.bones.length; i++) {
            Matrix4fc transform = this.placements[i] == null ? pose.transform(this.bones[i])
                    : placed.set(pose.transform(this.bones[i])).mul(this.placements[i]);

            for (int index = 0; index < 8; index++) {
                corner.set(cornerCoordinate(i, 0, index), cornerCoordinate(i, 1, index), cornerCoordinate(i, 2, index));
                transform.transformPosition(corner);
                farthest = Math.max(farthest, corner.length());
            }
        }

        return farthest;
    }

    /**
     * Returns one coordinate of a hitbox corner.
     *
     * @param hitbox index of the hitbox
     * @param axis   0 for X, 1 for Y, 2 for Z
     * @param corner corner index, 0 to 7, one bit per axis for the high side
     * @return the coordinate in the bone's frame, in model pixels
     */
    private float cornerCoordinate(int hitbox, int axis, int corner) {
        float half = this.halfSizes[hitbox * 3 + axis];

        return this.centers[hitbox * 3 + axis] + ((corner >> axis & 1) == 0 ? -half : half);
    }

    /**
     * Returns the bones of the model.
     *
     * @return the skeleton
     */
    public ModelSkeleton skeleton() {
        return this.skeleton;
    }

    /**
     * Finds an animation of the model.
     *
     * @param name full animation name, e.g. {@code animation.ballista.reload}
     * @return the animation, or null when the model has none of that name
     */
    @Nullable
    public ModelAnimation animation(String name) {
        return this.animations.get(name);
    }

    /**
     * Returns the number of hitboxes.
     *
     * @return number of hitboxes
     */
    public int size() {
        return this.bones.length;
    }

    /**
     * Returns the bone a hitbox belongs to.
     *
     * @param hitbox index of the hitbox
     * @return index of its bone
     */
    public int bone(int hitbox) {
        return this.bones[hitbox];
    }

    /**
     * Returns the own turn of a hitbox in its bone's frame, applied before the bone's transform.
     *
     * @param hitbox index of the hitbox
     * @return the turn, or null when the hitbox is not turned
     */
    @Nullable
    public Matrix4fc placement(int hitbox) {
        return this.placements[hitbox];
    }

    /**
     * Returns one coordinate of a hitbox centre.
     *
     * @param hitbox index of the hitbox
     * @param axis   0 for X, 1 for Y, 2 for Z
     * @return the coordinate in the bone's frame, in model pixels
     */
    public float center(int hitbox, int axis) {
        return this.centers[hitbox * 3 + axis];
    }

    /**
     * Returns one half size of a hitbox.
     *
     * @param hitbox index of the hitbox
     * @param axis   0 for X, 1 for Y, 2 for Z
     * @return half the size along that axis of the bone's frame, in model pixels
     */
    public float halfSize(int hitbox, int axis) {
        return this.halfSizes[hitbox * 3 + axis];
    }

    /**
     * Tells whether a hitbox stops entities.
     *
     * @param hitbox index of the hitbox
     * @return whether entities collide with it; every hitbox is hit by projectiles and aimed at anyway
     */
    public boolean solid(int hitbox) {
        return this.solid[hitbox];
    }

    /**
     * Returns how far from the entity position a hitbox can reach in any pose.
     *
     * @return the reach, in blocks
     */
    public double reach() {
        return this.reach;
    }
}
