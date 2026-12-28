package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import dev.artorias.obsidia.core.client.render.EntityLegs;
import dev.artorias.obsidia.torture.block.BurningStakeBlock;
import dev.artorias.obsidia.torture.capture.BurningStakes;
import dev.artorias.obsidia.torture.client.render.block.BurningStakeRenderer;
import mod.azure.azurelib.common.model.cache.AzBakedModelCache;
import mod.azure.azurelib.common.model.AzBakedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Render layer of every living entity renderer that winds the rope around a prisoner tied to a burning stake
 * ({@link BurningStakes#isHeld}, known to every client) and the post behind it: one turn around the body at the middle
 * of each rope wound around the post ({@link #WRAP_MIDDLES}), the legs left free, each tight around the body, the arms
 * and the clothes as the model is posed in this frame ({@link BurningStakePose}, {@link HurtPose}) and around the
 * post; a turn above or below the body of a small prisoner is left out. A turn follows the outline of the parts
 * cut at its height, closed around the post: straight pieces between its corners, each as long as its outer edge, so
 * the outer corners of the rope meet exactly. The rope is drawn out of the piece of twisted rope in the bone
 * {@code rope} of the burning stake model, so it has the texture of the stake. Everything follows from the pose of the
 * model and the scale of the entity, so every player sees the same. An entity not tied to a stake costs one field read
 * and a type check per frame.
 *
 * @param <T> living entity class of the renderer
 * @param <M> model class of the renderer
 */
public class BurningStakeRopeLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private static final float PIECE = 2.0F;
    private static final float ROPE = 1.0F;
    private static final float THICKER = 0.025F;
    private static final float CLOTHES = 0.25F;
    private static final float CHESTPLATE_GAP = 1.0F;
    /**
     * Heights of the middles of the ropes wound around the post of the model ({@code WRAPS} of its model script), in
     * pixels over the foot of the stake.
     */
    private static final float[] WRAP_MIDDLES = {22.5F, 30.0F};
    private static final float STEP_TOP = (float) (BurningStakeBlock.STEP_TOP * ModelUnits.PIXELS_PER_BLOCK);
    private static final float MODEL_FEET = (float) (PrisonerParts.MODEL_ORIGIN * ModelUnits.PIXELS_PER_BLOCK);
    private static final float POST_FROM_PRISONER = 4.0F;
    private static final float POST_HALF = 2.0F;
    private static final int MAX_POINTS = 512;
    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static final float[] XS = new float[MAX_POINTS];
    private static final float[] ZS = new float[MAX_POINTS];
    private static final int[] ORDER = new int[MAX_POINTS];
    private static final int[] HULL = new int[MAX_POINTS + 1];
    private static final Vector3f[] CORNERS = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(),
            new Vector3f(), new Vector3f()};
    private static final Quaternionf TURN = new Quaternionf();
    private static final int MAX_DEPTH = 8;
    private static final Matrix4f[] MATRICES = new Matrix4f[MAX_DEPTH + 1];

    static {
        for (int i = 0; i < MATRICES.length; i++) {
            MATRICES[i] = new Matrix4f();
        }
    }

    private static int count;
    private static @Nullable AzBakedModel ropeModel;
    private static @Nullable Part rope;

    /**
     * Creates the layer.
     *
     * @param renderer the renderer this layer belongs to
     */
    public BurningStakeRopeLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    /**
     * Creates the layer for one renderer, with the renderer's own entity and model types. The loader part of the mod
     * adds it to every living entity renderer, players included.
     *
     * @param <E>      living entity class of the renderer
     * @param <N>      model class of the renderer
     * @param renderer the renderer
     * @return the layer for the renderer
     */
    @SuppressWarnings("unchecked")
    public static <E extends LivingEntity, N extends EntityModel<E>> BurningStakeRopeLayer<E, N> forRenderer(LivingEntityRenderer<?, ?> renderer) {
        return new BurningStakeRopeLayer<>((LivingEntityRenderer<E, N>) renderer);
    }

    /**
     * Draws the rope if the entity is tied to a burning stake and is visible.
     *
     * @param poseStack       pose stack in the model space of the renderer
     * @param bufferSource    render buffers
     * @param packedLight     packed light of the entity
     * @param entity          entity being rendered
     * @param limbSwing       limb swing, unused
     * @param limbSwingAmount limb swing amount, unused
     * @param partialTick     fraction of the current tick, unused
     * @param ageInTicks      entity age in ticks, unused
     * @param netHeadYaw      head yaw, unused
     * @param headPitch       head pitch, unused
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!BurningStakes.isHeld(entity) || entity.isInvisible())
            return;

        M model = getParentModel();
        PrisonerParts parts = PrisonerParts.of(model);
        Part piece = currentRope();

        if (parts == null || parts.body() == null || piece == null)
            return;

        float scale = PrisonerParts.getScale();
        float gap = CLOTHES + (entity.getItemBySlot(EquipmentSlot.CHEST).isEmpty() ? 0.0F : CHESTPLATE_GAP);
        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutout(BurningStakeRenderer.TEXTURE));

        poseStack.pushPose();
        EntityLegs.applyBodyPose(poseStack, model);

        for (float middle : WRAP_MIDDLES) {
            wind(poseStack, buffer, packedLight, piece, parts, MODEL_FEET - (middle - STEP_TOP) / scale, gap, scale);
        }

        poseStack.popPose();
    }

    /**
     * Returns the piece of rope of the loaded stake model, taken from it again after a resource reload.
     *
     * @return the piece, or {@code null} if the model is missing
     */
    private static @Nullable Part currentRope() {
        AzBakedModel model = AzBakedModelCache.getInstance().getNullable(BurningStakeRenderer.MODEL);

        if (model == null)
            return null;

        if (rope == null || ropeModel != model) {
            rope = Part.of(model, BurningStakeRenderer.ROPE_BONE);
            ropeModel = model;
        }

        return rope;
    }

    /**
     * Winds one turn of rope around the parts and the post, centred at a height; none if no part reaches the height.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param piece     piece of rope
     * @param parts     parts of the prisoner: the rope goes around the body and the arms
     * @param height    height of the middle of the turn, in model pixels with y pointing down
     * @param gap       how far clothes and armor stand out of the parts
     * @param scale     size of a model pixel in world pixels
     */
    private static void wind(PoseStack poseStack, VertexConsumer buffer, int light, Part piece, PrisonerParts parts, float height, float gap,
                             float scale) {
        count = 0;
        cut(parts.body(), height);
        cut(parts.rightArm(), height);
        cut(parts.leftArm(), height);
        cut(parts.crossedArms(), height);

        if (count == 0)
            return;

        float post = POST_FROM_PRISONER / scale;
        float half = POST_HALF / scale;

        add(-half, post - half);
        add(half, post - half);
        add(-half, post + half);
        add(half, post + half);
        drawHull(poseStack, buffer, light, piece, height, gap + ROPE / 2.0F, hull());
    }

    /**
     * Adds the points where the cubes of a part and of its children cross a height to the points of the turn. The pose
     * of the part goes into the matrix of its depth; children deeper than {@link #MAX_DEPTH} are left out.
     *
     * @param part  the part
     * @param y     the height
     */
    private static void cut(@Nullable ModelPart part, float y) {
        if (part != null)
            cut(0, part, y);
    }

    /**
     * Adds where the edges of a part's cubes and of its children cross a height to the points of the turn.
     *
     * @param depth how deep in the tree of parts the part is, {@code 0} for a part of the model
     * @param part  the part
     * @param y     the height, in model pixels with y pointing down
     */
    private static void cut(int depth, ModelPart part, float y) {
        if (!part.visible || depth == MAX_DEPTH)
            return;

        Matrix4f matrix = pose(depth == 0 ? MATRICES[1].identity() : MATRICES[depth + 1].set(MATRICES[depth]), part);
        ModelPartAccessor accessor = (ModelPartAccessor) (Object) part;

        for (ModelPart.Cube cube : accessor.obsidia$getCubes()) {
            corners(cube, matrix);

            for (int[] edge : EDGES) {
                Vector3f from = CORNERS[edge[0]];
                Vector3f to = CORNERS[edge[1]];

                if ((from.y - y) * (to.y - y) > 0.0F || from.y == to.y)
                    continue;

                float share = (y - from.y) / (to.y - from.y);

                add(from.x + (to.x - from.x) * share, from.z + (to.z - from.z) * share);
            }
        }

        for (ModelPart child : accessor.obsidia$getChildren().values()) {
            cut(depth + 1, child, y);
        }
    }

    /**
     * Moves a pose to the pivot of a part and turns and scales it like vanilla does before drawing the part.
     *
     * @param matrix pose of the parent, in model pixels, changed
     * @param part   the part
     * @return the matrix
     */
    private static Matrix4f pose(Matrix4f matrix, ModelPart part) {
        return matrix.translate(part.x, part.y, part.z).rotateZYX(part.zRot, part.yRot, part.xRot).scale(part.xScale, part.yScale, part.zScale);
    }

    /**
     * Puts the eight corners of a cube, moved by a pose, into {@link #CORNERS}, numbered by their bits: x, y, z.
     *
     * @param cube   the cube
     * @param matrix the pose
     */
    private static void corners(ModelPart.Cube cube, Matrix4f matrix) {
        for (int i = 0; i < CORNERS.length; i++) {
            CORNERS[i].set((i & 1) == 0 ? cube.minX : cube.maxX, (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ);
            matrix.transformPosition(CORNERS[i]);
        }
    }

    /**
     * Adds a point to the points of the turn, while there is room.
     *
     * @param x X in model pixels
     * @param z Z in model pixels
     */
    private static void add(float x, float z) {
        if (count == MAX_POINTS)
            return;

        XS[count] = x;
        ZS[count] = z;
        count++;
    }

    /**
     * Finds the convex outline of the points of the turn (Andrew's monotone chain) into {@link #HULL}, counterclockwise
     * seen with x to the right and z down, without points on its edges.
     *
     * @return number of corners of the outline
     */
    private static int hull() {
        for (int i = 0; i < count; i++) {
            ORDER[i] = i;
        }

        for (int i = 1; i < count; i++) {
            int point = ORDER[i];
            int j = i - 1;

            while (j >= 0 && (XS[ORDER[j]] > XS[point] || XS[ORDER[j]] == XS[point] && ZS[ORDER[j]] > ZS[point])) {
                ORDER[j + 1] = ORDER[j];
                j--;
            }

            ORDER[j + 1] = point;
        }

        int size = 0;

        for (int i = 0; i < count; i++) {
            while (size >= 2 && cross(HULL[size - 2], HULL[size - 1], ORDER[i]) <= 0.0F) {
                size--;
            }

            HULL[size++] = ORDER[i];
        }

        int lower = size + 1;

        for (int i = count - 2; i >= 0; i--) {
            while (size >= lower && cross(HULL[size - 2], HULL[size - 1], ORDER[i]) <= 0.0F) {
                size--;
            }

            HULL[size++] = ORDER[i];
        }

        return size - 1;
    }

    /**
     * Returns the cross product of the way from the first point to the second and from the first to the third,
     * positive for a left turn.
     *
     * @param first  index of the first point
     * @param second index of the second point
     * @param third  index of the third point
     * @return the cross product
     */
    private static float cross(int first, int second, int third) {
        return (XS[second] - XS[first]) * (ZS[third] - ZS[first]) - (ZS[second] - ZS[first]) * (XS[third] - XS[first]);
    }

    /**
     * Draws a turn of rope around the outline: along every edge, moved out of it by a distance, a straight rope from
     * the corner of the outer edges with the edge before to the corner with the edge after, in pieces of about
     * {@link #PIECE}. Every other edge is {@link #THICKER} thicker on each side (the last of an odd number twice as
     * much), so where two edges overlap at a corner their faces never lie in one plane and do not flicker.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param piece     piece of rope
     * @param y         height of the middle of the turn
     * @param out       how far the middle of the rope lies out of the outline
     * @param corners   number of corners of the outline in {@link #HULL}
     */
    private static void drawHull(PoseStack poseStack, VertexConsumer buffer, int light, Part piece, float y, float out, int corners) {
        if (corners < 3)
            return;

        float edge = out + ROPE / 2.0F;

        for (int i = 0; i < corners; i++) {
            int before = HULL[(i + corners - 1) % corners];
            int corner = HULL[i];
            int next = HULL[(i + 1) % corners];
            int after = HULL[(i + 2) % corners];
            float dx = XS[next] - XS[corner];
            float dz = ZS[next] - ZS[corner];
            float length = Mth.sqrt(dx * dx + dz * dz);

            if (length <= 0.0F)
                continue;

            dx /= length;
            dz /= length;

            float startTurn = turn(XS[corner] - XS[before], ZS[corner] - ZS[before], dx, dz);
            float endTurn = turn(dx, dz, XS[after] - XS[next], ZS[after] - ZS[next]);
            float start = -edge * (float) Math.tan(startTurn / 2.0F);
            float end = length + edge * (float) Math.tan(endTurn / 2.0F);
            float x0 = XS[corner] + dz * out;
            float z0 = ZS[corner] - dx * out;
            int pieces = Math.max(1, Mth.ceil((end - start) / PIECE));
            float step = (end - start) / pieces;
            float angle = (float) Math.atan2(-dz, dx);
            int size = corners % 2 == 1 && i == corners - 1 ? 2 : i % 2;
            float thick = 1.0F + 2.0F * THICKER * size / ROPE;

            TURN.rotationY(angle);

            for (int index = 0; index < pieces; index++) {
                float along = start + step * (index + 0.5F);

                poseStack.pushPose();
                poseStack.translate(x0 + dx * along, y, z0 + dz * along);
                poseStack.mulPose(TURN);
                poseStack.scale(step / PIECE, thick, thick);
                piece.draw(poseStack.last(), buffer, light, OverlayTexture.NO_OVERLAY);
                poseStack.popPose();
            }
        }
    }

    /**
     * Returns the angle a way turns by from one direction to the next.
     *
     * @param ax X of the first direction
     * @param az Z of the first direction
     * @param bx X of the next direction
     * @param bz Z of the next direction
     * @return the turn, 0 to pi, in radians
     */
    private static float turn(float ax, float az, float bx, float bz) {
        return Math.abs((float) Math.atan2(ax * bz - az * bx, ax * bx + az * bz));
    }
}
