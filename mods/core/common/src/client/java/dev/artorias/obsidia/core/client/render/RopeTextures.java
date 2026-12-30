package dev.artorias.obsidia.core.client.render;

import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import mod.azure.azurelib.cache.object.GeoCube;
import mod.azure.azurelib.cache.object.GeoQuad;
import mod.azure.azurelib.cache.object.GeoVertex;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.AzRendererPipelineContext;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Keeps the density of the texture of moving ropes in an AzureLib model: only texture coordinates of the corners of
 * their side faces change, no face is added, and the rope bones are found once per baked model and then recognised by
 * identity. A scaled rope ({@link ScaledRope}, a bone that an animation scales on one axis) neither squeezes nor
 * stretches its texture: the side faces show the part of it as long as the rope is now, measured from the holding
 * point, reading the texture continued beyond the face when the rope is longer than modelled. A running rope
 * ({@link RunningRope}) shifts the texture of its side faces towards its drum by the length the drum has wound, modulo
 * the period of the texture. The cubes of a rope bone must not be turned within the bone.
 * <p>
 * One instance belongs to one model renderer, which calls {@link #begin} when a pass starts, {@link #prepareBone} from
 * {@code boneRenderOverride} (AzureLib calls the base drawing of the cubes directly, so that cannot be overridden),
 * {@link #endBone} before the child bones, {@link #prepareCube} before each cube and {@link #writeQuad} for each quad.
 */
public final class RopeTextures {
    private static final float PIXELS_PER_BLOCK = (float) ModelUnits.PIXELS_PER_BLOCK;
    private static final int NO_ROPE = 0;
    private static final int SCALED_ROPE = 1;
    private static final int RUNNING_ROPE = 2;
    private static final RopeBones NO_BONES = new RopeBones(new AzBone[0], new boolean[0], new AzBone[0], new AzBone[0], new RunningRope[0]);
    private static final int QUAD_CORNERS = 4;
    private static final float ROPE_END_TOLERANCE = 1.0E-5F;

    private final List<ScaledRope> scaledRopes;
    private final List<RunningRope> runningRopes;
    private final Map<AzBakedModel, RopeBones> bonesByModel = new WeakHashMap<>();
    private final Vector3f corner = new Vector3f();
    private final Vector3f ropeDrumPivot = new Vector3f();
    @Nullable
    private AzBakedModel ropesModel;
    private RopeBones ropes = NO_BONES;
    private int ropeMode = NO_ROPE;
    private int ropeAxis;
    private float ropeFactor;
    private float ropeEnd;
    private boolean ropeHeldAtPivot;

    /**
     * Creates the rope handling of one model renderer.
     *
     * @param scaledRopes  ropes that animations shorten or stretch: their texture is cut or continued, not squeezed or
     *                     stretched
     * @param runningRopes ropes whose texture runs along them while a drum turns
     */
    public RopeTextures(List<ScaledRope> scaledRopes, List<RunningRope> runningRopes) {
        this.scaledRopes = scaledRopes;
        this.runningRopes = runningRopes;
    }

    /**
     * A rope that animations shorten or stretch by scaling its bone on one axis: its side faces keep the density of
     * their texture, which stays fixed at one point of the rope (the holding point) while the rope's length changes
     * around it; the rest of the texture is cut off or continued beyond the other end. A rope stretched above its
     * modelled length reads texture beyond the end of its side faces away from the holding point: the texture of
     * each such face continues there for the extra length of the longest stretch (texels outside the face's UV). The
     * rope bone holds only the rope, its cubes not turned within the bone.
     *
     * @param bone        name of the bone holding the rope
     * @param heldAtPivot whether the texture is held at the bone's pivot (a rope fixed where it pivots, wound or
     *                    stretched at its other end); otherwise it is held at the end of the rope away from the
     *                    pivot (a rope running out over its pivot, like over a pulley)
     */
    public record ScaledRope(String bone, boolean heldAtPivot) {
    }

    /**
     * A rope wound onto or off a drum: while the drum turns, the texture of the rope's side faces runs along the rope
     * towards the drum or away from it, by the length of rope the drum winds. The texture of each side face must
     * repeat every {@code periodPixels} along the rope and continue for one more period beyond the drum end of the
     * face (texels outside the face's UV); the rope bone holds only the rope, its cubes not turned within the bone.
     *
     * @param bone            name of the bone holding the rope
     * @param drum            name of the drum bone
     * @param drumAxis        axis the drum turns around
     * @param pixelsPerRadian model pixels the rope runs towards the drum per radian of the drum's turn, the turn
     *                        counted like the rotation of Blockbench's keyframes around that axis
     * @param periodPixels    length after which the texture of the rope repeats, in model pixels
     */
    public record RunningRope(String bone, String drum, Direction.Axis drumAxis, float pixelsPerRadian, float periodPixels) {
        /**
         * A rope wound onto or off a drum turning around X.
         *
         * @param bone            name of the bone holding the rope
         * @param drum            name of the drum bone, turning around X
         * @param pixelsPerRadian model pixels the rope runs towards the drum per radian of the drum's turn, the turn
         *                        counted like the X rotation of Blockbench's keyframes
         * @param periodPixels    length after which the texture of the rope repeats, in model pixels
         */
        public RunningRope(String bone, String drum, float pixelsPerRadian, float periodPixels) {
            this(bone, drum, Direction.Axis.X, pixelsPerRadian, periodPixels);
        }
    }

    /**
     * Ropes found in one baked model.
     *
     * @param scaled      bones of the scaled ropes
     * @param heldAtPivot whether the texture of each of them is held at the pivot
     * @param running     bones of the running ropes
     * @param drums       drum of each of them
     * @param tuning      tuning of each of them
     */
    private record RopeBones(AzBone[] scaled, boolean[] heldAtPivot, AzBone[] running, AzBone[] drums, RunningRope[] tuning) {
    }

    /**
     * Starts a pass over a model: no rope is active, and the ropes of the model are taken. AzureLib draws every animated
     * object from its own copy of the baked model, so the ropes are kept per copy, found when it is first drawn and
     * forgotten with it.
     *
     * @param model baked model drawn in the pass
     */
    public void begin(AzBakedModel model) {
        this.ropeMode = NO_ROPE;

        if (model == this.ropesModel)
            return;

        RopeBones found = this.bonesByModel.get(model);

        if (found == null) {
            found = findRopeBones(model);
            this.bonesByModel.put(model, found);
        }

        this.ropesModel = model;
        this.ropes = found;
    }

    /**
     * Finds the rope bones and the drums of the running ropes in a baked model, once per model; ropes and drums the
     * model does not have are left out.
     *
     * @param model baked model
     * @return the ropes of the model
     */
    private RopeBones findRopeBones(AzBakedModel model) {
        List<ScaledRope> scaled = this.scaledRopes.stream().filter(rope -> model.getBoneOrNull(rope.bone()) != null).toList();
        boolean[] heldAtPivot = new boolean[scaled.size()];

        for (int i = 0; i < heldAtPivot.length; i++) {
            heldAtPivot[i] = scaled.get(i).heldAtPivot();
        }

        List<RunningRope> running = this.runningRopes.stream()
                .filter(rope -> model.getBoneOrNull(rope.bone()) != null && model.getBoneOrNull(rope.drum()) != null).toList();

        return new RopeBones(scaled.stream().map(rope -> model.getBoneOrNull(rope.bone())).toArray(AzBone[]::new), heldAtPivot,
                running.stream().map(rope -> model.getBoneOrNull(rope.bone())).toArray(AzBone[]::new),
                running.stream().map(rope -> model.getBoneOrNull(rope.drum())).toArray(AzBone[]::new),
                running.toArray(RunningRope[]::new));
    }

    /**
     * Prepares the texture of a bone whose cubes are drawn next: a rope bone becomes the active rope, any other bone
     * ends the active one.
     *
     * @param bone bone whose cubes are drawn next
     */
    public void prepareBone(AzBone bone) {
        RopeBones found = this.ropes;

        this.ropeMode = NO_ROPE;

        for (int i = 0; i < found.scaled().length; i++) {
            if (found.scaled()[i] == bone) {
                prepareScaledRope(bone, found.heldAtPivot()[i]);
                return;
            }
        }

        for (int i = 0; i < found.running().length; i++) {
            if (found.running()[i] == bone) {
                prepareRunningRope(found.tuning()[i], found.drums()[i]);
                return;
            }
        }
    }

    /**
     * Ends the active rope, so neither the child bones nor anything drawn after the bone is affected.
     */
    public void endBone() {
        this.ropeMode = NO_ROPE;
    }

    /**
     * Prepares keeping the texture density of a scaled rope: the rope axis is the one whose scale differs most from
     * 1; a rope not scaled is drawn as usual.
     *
     * @param bone        rope bone
     * @param heldAtPivot whether the texture is held at the bone's pivot rather than at the far end of the rope
     */
    private void prepareScaledRope(AzBone bone, boolean heldAtPivot) {
        float scaleX = bone.getScaleX(), scaleY = bone.getScaleY(), scaleZ = bone.getScaleZ();
        float stretchX = Math.abs(scaleX - 1.0F), stretchY = Math.abs(scaleY - 1.0F), stretchZ = Math.abs(scaleZ - 1.0F);

        if (stretchX == 0.0F && stretchY == 0.0F && stretchZ == 0.0F)
            return;

        this.ropeMode = SCALED_ROPE;
        this.ropeHeldAtPivot = heldAtPivot;

        if (stretchX >= stretchY && stretchX >= stretchZ) {
            this.ropeAxis = 0;
            this.ropeFactor = scaleX;
            this.ropeEnd = bone.getPivotX() / PIXELS_PER_BLOCK;
        } else if (stretchY >= stretchZ) {
            this.ropeAxis = 1;
            this.ropeFactor = scaleY;
            this.ropeEnd = bone.getPivotY() / PIXELS_PER_BLOCK;
        } else {
            this.ropeAxis = 2;
            this.ropeFactor = scaleZ;
            this.ropeEnd = bone.getPivotZ() / PIXELS_PER_BLOCK;
        }
    }

    /**
     * Prepares shifting the texture of a running rope: the length wound by the drum's turn from its rest pose, modulo
     * the period of the texture, gives how far the texture is shifted towards the drum. AzureLib keeps the X and Y
     * rotations of a bone with the opposite sign of Blockbench's keyframes and the Z rotation with the same sign. The
     * rope axis and the drum end are taken per cube in {@link #prepareCube}.
     *
     * @param rope tuning of the rope
     * @param drum drum bone
     */
    private void prepareRunningRope(RunningRope rope, AzBone drum) {
        float turn = switch (rope.drumAxis()) {
            case X -> drum.getInitialAzSnapshot().getRotX() - drum.getRotX();
            case Y -> drum.getInitialAzSnapshot().getRotY() - drum.getRotY();
            case Z -> drum.getRotZ() - drum.getInitialAzSnapshot().getRotZ();
        };
        float wound = turn * rope.pixelsPerRadian();
        float period = rope.periodPixels();
        float phase = wound % period;

        if (phase < 0.0F)
            phase += period;

        this.ropeMode = RUNNING_ROPE;
        this.ropeFactor = phase == 0.0F ? 0.0F : period - phase;
        this.ropeDrumPivot.set(drum.getPivotX(), drum.getPivotY(), drum.getPivotZ()).div(PIXELS_PER_BLOCK);
    }

    /**
     * Prepares a cube about to be drawn: a cube of a running rope takes its longest side as the rope axis and the drum
     * pivot on that axis as the drum end.
     *
     * @param cube cube of the bone being drawn
     */
    public void prepareCube(GeoCube cube) {
        if (this.ropeMode != RUNNING_ROPE)
            return;

        double x = cube.size().x, y = cube.size().y, z = cube.size().z;
        this.ropeAxis = x >= y && x >= z ? 0 : y >= z ? 1 : 2;
        this.ropeEnd = this.ropeDrumPivot.get(this.ropeAxis);
    }

    /**
     * Writes a side face of the active rope with its texture coordinates moved, see the class description. Each
     * corner is paired with its neighbour at the other end of the rope. A scaled rope gives each corner the texture
     * coordinates its own place would have if the texture were scaled by the rope's scale around the holding point:
     * the texture coordinates of the holding point (found between the corner and its pair) plus the corner's own
     * distance from them times the scale, so a corner at the holding point keeps its own. A running rope moves every
     * corner towards the drum end by the shift over the face's length, reading the texture continued beyond that end.
     *
     * @param context   render context of the model
     * @param quad      quad of a cube
     * @param poseState pose of the cube
     * @param normal    normal of the quad in the pose
     * @return whether the quad was written; a quad outside an active rope, one drawn with another texture and an end
     *         face of the rope, whose corners all lie at one end, are not
     */
    public boolean writeQuad(AzRendererPipelineContext<?, ?> context, GeoQuad quad, Matrix4f poseState, Vector3f normal) {
        if (this.ropeMode == NO_ROPE || context.getTextureOverride() != null)
            return false;

        GeoVertex[] vertices = quad.vertices();

        if (vertices.length != QUAD_CORNERS)
            return false;

        int axis = this.ropeAxis;
        float min = vertices[0].position().get(axis), max = min;

        for (int i = 1; i < QUAD_CORNERS; i++) {
            float along = vertices[i].position().get(axis);
            min = Math.min(min, along);
            max = Math.max(max, along);
        }

        if (max - min < ROPE_END_TOLERANCE)
            return false;

        float far = Math.abs(max - this.ropeEnd) >= Math.abs(min - this.ropeEnd) ? max : min;
        boolean scaled = this.ropeMode == SCALED_ROPE;
        float hold = this.ropeHeldAtPivot ? this.ropeEnd : far;
        float factor = scaled ? 1.0F - this.ropeFactor : this.ropeFactor / ((max - min) * PIXELS_PER_BLOCK);
        VertexConsumer buffer = context.vertexConsumer();
        float red = context.red();
        float green = context.green();
        float blue = context.blue();
        float alpha = context.alpha();
        int overlay = context.packedOverlay();
        int light = context.packedLight();

        for (int i = 0; i < QUAD_CORNERS; i++) {
            GeoVertex vertex = vertices[i];
            float along = vertex.position().get(axis);
            GeoVertex next = vertices[(i + 1) % QUAD_CORNERS];
            GeoVertex pair = Math.abs(next.position().get(axis) - along) >= ROPE_END_TOLERANCE
                    ? next : vertices[(i + QUAD_CORNERS - 1) % QUAD_CORNERS];
            float u = vertex.texU(), v = vertex.texV();

            if (scaled) {
                float towardsHold = factor * (hold - along) / (pair.position().get(axis) - along);
                u += (pair.texU() - u) * towardsHold;
                v += (pair.texV() - v) * towardsHold;
            } else {
                boolean atFar = Math.abs(along - far) < ROPE_END_TOLERANCE;
                float sign = atFar ? -1.0F : 1.0F;
                u += (u - pair.texU()) * sign * factor;
                v += (v - pair.texV()) * sign * factor;
            }

            Vector3f position = poseState.transformPosition(vertex.position(), this.corner);
            buffer.vertex(position.x, position.y, position.z, red, green, blue, alpha, u, v, overlay, light, normal.x, normal.y,
                    normal.z);
        }

        return true;
    }
}
