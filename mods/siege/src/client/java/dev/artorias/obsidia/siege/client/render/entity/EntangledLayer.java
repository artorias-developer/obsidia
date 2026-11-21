package dev.artorias.obsidia.siege.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.EntangledEntity;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import dev.artorias.obsidia.core.client.mixin.AgeableListModelAccessor;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.List;

/**
 * Render layer of every living entity renderer that draws the ropes of a bola around the legs of an entangled entity
 * ({@link EntangledEntity}, synced to every client) together with the three iron weights hanging from them. Two rope
 * loops wind around the legs near the ground, the weights sit right against the outside of the lower loop, at its
 * height. Ropes and weights are the bola's: 0.5 px ropes and
 * 1 px weights with the bola's rope and the pixels of its weights ({@link #TEXTURE}, painted from the bola texture).
 * <p>
 * The layer draws in the model space of the renderer (pixels, y pointing down). Only humanoids get entangled, so the
 * loops always tie two legs (with a player's trouser layers), found by their shape in any humanoid model
 * ({@link EntityLegs}): measured from the cubes of the visible leg parts where they are now, so they fit every
 * humanoid model and follow shifted legs, like a crouching player's; the legs only shuffle while the
 * entity is entangled ({@code LivingEntityRendererMixin}). In boots or leggings the loops stay off the legs by
 * the armor's thickness ({@link #armorGap}); for a baby the layer is scaled like the model's body. A model whose legs
 * cannot be found gets no ropes, nor do entities drawn by other renderers (e.g. GeckoLib ones). The boxes are built in
 * code, since their size follows the entity; the rope and iron come from {@link #TEXTURE}. A not entangled entity costs
 * one synced value read per frame.
 *
 * @param <T> living entity class of the renderer
 * @param <M> model class of the renderer
 */
public class EntangledLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    /**
     * Texture of the ropes and weights.
     */
    public static final ResourceLocation TEXTURE = ObsidiaSiege.REGISTRAR.id("textures/entity/entangled.png");
    /**
     * Thickness of a rope, in model pixels.
     */
    public static final float ROPE_THICKNESS = 0.5F;
    /**
     * Gap between the legs of a humanoid and the inside of a loop when it wears boots, in model pixels: the boots stand
     * out of the leg by as much. Without armor the loops lie right on the legs (a player's trouser layer lies inside the
     * rope), and right on the hitbox for other models.
     */
    public static final float BOOTS_GAP = 1.0F;
    /**
     * Gap between the legs of a humanoid and the inside of a loop when it wears leggings but no boots, in model pixels:
     * the leggings stand out of the leg by as much.
     */
    public static final float LEGGINGS_GAP = 0.5F;
    /**
     * Height of the middle of the lower loop above the ground, in model pixels.
     */
    public static final float LOWER_LOOP_HEIGHT = 2.5F;
    /**
     * Height of the middle of the upper loop above the ground, in model pixels.
     */
    public static final float UPPER_LOOP_HEIGHT = 5.0F;
    /**
     * Size of the core of a weight, in model pixels, like the bola's weights.
     */
    public static final float WEIGHT_SIZE = 1.0F;
    /**
     * Length of the nubs through a weight along every axis, in model pixels: they stick out a quarter pixel on every
     * side, like on the bola.
     */
    public static final float NUB_LENGTH = 1.5F;
    /**
     * Thickness of the nubs of a weight, in model pixels.
     */
    public static final float NUB_THICKNESS = 0.5F;

    private static final float PIXEL = (float) (1.0 / ModelUnits.PIXELS_PER_BLOCK);
    private static final float FRONT_WEIGHT_SHIFT = -0.3F;
    private static final float SIDE_WEIGHT_SHIFT = 0.3F;
    private static final float BACK_WEIGHT_SHIFT = 0.4F;
    private static final float MAX_ROPE_PIECE = 24.0F;
    private static final int TEXTURE_SIZE = 64;
    private static final int TEXELS_PER_PIXEL = 2;
    private static final int ROPE_V = 0;
    private static final int ROPE_DOWN_V = 1;
    private static final int ROPE_END_V = 2;
    private static final int WEIGHT_V = 8;
    private static final int WEIGHT_FACE_TEXELS = 2;
    private static final int NUB_V = 10;
    private static final int NUB_SIDE_TEXELS = 3;
    private static final int NUB_END_U = 3;
    private static final int X = 0;
    private static final int Y = 1;
    private static final int Z = 2;
    private static final float[] BOX_FROM = new float[3];
    private static final float[] BOX_TO = new float[3];
    private static final float[] CORNER = new float[3];
    private static final float[] RECTANGLE = new float[4];

    /**
     * Creates the layer.
     *
     * @param renderer the renderer this layer belongs to
     */
    public EntangledLayer(RenderLayerParent<T, M> renderer) {
        super(renderer);
    }

    /**
     * Adds the layer to every living entity renderer, players included.
     */
    public static void init() {
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> register(renderer, helper));
    }

    /**
     * Adds the layer to one renderer, with the renderer's own entity and model types.
     *
     * @param <E>      living entity class of the renderer
     * @param <N>      model class of the renderer
     * @param renderer the renderer
     * @param helper   Fabric helper that adds the layer
     */
    @SuppressWarnings("unchecked")
    private static <E extends LivingEntity, N extends EntityModel<E>> void register(LivingEntityRenderer<?, ?> renderer,
                                                                                LivingEntityFeatureRendererRegistrationCallback.RegistrationHelper helper) {
        helper.register(new EntangledLayer<>((LivingEntityRenderer<E, N>) renderer));
    }

    /**
     * Draws the ropes and weights if the entity is entangled and visible.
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
        if (!((EntangledEntity) entity).obsidia$isEntangled() || entity.isInvisible())
            return;

        M model = getParentModel();
        List<EntityLegs.Leg> legs = EntityLegs.of(model);

        if (model.riding || legs.isEmpty())
            return;

        VertexConsumer buffer = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        int overlay = LivingEntityRenderer.getOverlayCoords(entity, 0.0F);

        poseStack.pushPose();

        if (model instanceof AgeableListModel<?> ageable && model.young) {
            AgeableListModelAccessor baby = (AgeableListModelAccessor) ageable;
            float scale = 1.0F / baby.obsidia$getBabyBodyScale();

            poseStack.scale(scale, scale, scale);
            poseStack.translate(0.0F, baby.obsidia$getBodyYOffset() * PIXEL, 0.0F);
        }

        poseStack.scale(PIXEL, PIXEL, PIXEL);
        drawAroundLegs(poseStack.last(), buffer, packedLight, overlay, armorGap(entity), legs);
        poseStack.popPose();
    }

    /**
     * Draws the loops around the legs of a humanoid: around the cubes
     * of the visible leg parts where they are now (hidden parts left out), widened by a gap, with the ground at the lowest leg end.
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param gap     gap between the legs and the loops, see {@link #armorGap}
     * @param legs    the legs the loops tie together
     */
    private static void drawAroundLegs(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, float gap, List<EntityLegs.Leg> legs) {
        float minX = Float.MAX_VALUE;
        float maxX = -Float.MAX_VALUE;
        float minZ = Float.MAX_VALUE;
        float maxZ = -Float.MAX_VALUE;
        float ground = -Float.MAX_VALUE;

        for (int legIndex = 0; legIndex < legs.size(); legIndex++) {
            EntityLegs.Leg leg = legs.get(legIndex);

            if (!leg.part().visible)
                continue;

            float x = leg.x();
            float y = leg.y();
            float z = leg.z();
            List<ModelPart.Cube> cubes = ((ModelPartAccessor) (Object) leg.part()).obsidia$getCubes();

            for (int cubeIndex = 0; cubeIndex < cubes.size(); cubeIndex++) {
                ModelPart.Cube cube = cubes.get(cubeIndex);

                minX = Math.min(minX, x + cube.minX);
                maxX = Math.max(maxX, x + cube.maxX);
                minZ = Math.min(minZ, z + cube.minZ);
                maxZ = Math.max(maxZ, z + cube.maxZ);
                ground = Math.max(ground, y + cube.maxY);
            }
        }

        if (ground == -Float.MAX_VALUE)
            return;

        draw(pose, buffer, light, overlay, (minX + maxX) / 2.0F, (minZ + maxZ) / 2.0F, (maxX - minX) / 2.0F + gap,
                (maxZ - minZ) / 2.0F + gap, ground);
    }

    /**
     * Returns how far the loops stay off the legs of a humanoid, so armor on the legs does not cover them.
     *
     * @param entity the entity
     * @return {@link #BOOTS_GAP} with boots, {@link #LEGGINGS_GAP} with leggings only, otherwise 0
     */
    private static float armorGap(LivingEntity entity) {
        if (!entity.getItemBySlot(EquipmentSlot.FEET).isEmpty())
            return BOOTS_GAP;

        return entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty() ? 0.0F : LEGGINGS_GAP;
    }

    /**
     * Draws two rope loops around a rectangle at {@link #LOWER_LOOP_HEIGHT} and {@link #UPPER_LOOP_HEIGHT} above the
     * ground and three weights right against the outside of the lower loop, at its height: one in front, one at the
     * side, one behind, a little off the middle.
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param centerX x of the middle of the rectangle
     * @param centerZ z of the middle of the rectangle
     * @param halfX   half of the rectangle along x, the inside of the loops
     * @param halfZ   half of the rectangle along z, the inside of the loops
     * @param ground  y of the ground
     */
    private static void draw(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, float centerX, float centerZ, float halfX,
                             float halfZ, float ground) {
        drawLoop(pose, buffer, light, overlay, centerX, centerZ, halfX, halfZ, ground - LOWER_LOOP_HEIGHT);
        drawLoop(pose, buffer, light, overlay, centerX, centerZ, halfX, halfZ, ground - UPPER_LOOP_HEIGHT);

        float weightY = ground - LOWER_LOOP_HEIGHT;
        float out = ROPE_THICKNESS + NUB_LENGTH / 2.0F;

        drawWeight(pose, buffer, light, overlay, centerX + halfX * FRONT_WEIGHT_SHIFT, weightY, centerZ - halfZ - out);
        drawWeight(pose, buffer, light, overlay, centerX + halfX + out, weightY, centerZ + halfZ * SIDE_WEIGHT_SHIFT);
        drawWeight(pose, buffer, light, overlay, centerX + halfX * BACK_WEIGHT_SHIFT, weightY, centerZ + halfZ + out);
    }

    /**
     * Draws one rope loop: the front and back ropes reach the outer corners, the side ropes end at their inner faces,
     * so the corners close exactly.
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param centerX x of the middle of the loop
     * @param centerZ z of the middle of the loop
     * @param insideX half of the inside of the loop along x
     * @param insideZ half of the inside of the loop along z
     * @param height  y of the middle of the rope
     */
    private static void drawLoop(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, float centerX, float centerZ, float insideX,
                                 float insideZ, float height) {
        float y0 = height - ROPE_THICKNESS / 2.0F;
        float y1 = height + ROPE_THICKNESS / 2.0F;
        float x0 = centerX - insideX;
        float x1 = centerX + insideX;
        float z0 = centerZ - insideZ;
        float z1 = centerZ + insideZ;

        setBox(x0 - ROPE_THICKNESS, y0, z0 - ROPE_THICKNESS, x1 + ROPE_THICKNESS, y1, z0);
        drawRope(pose, buffer, light, overlay, X);
        setBox(x0 - ROPE_THICKNESS, y0, z1, x1 + ROPE_THICKNESS, y1, z1 + ROPE_THICKNESS);
        drawRope(pose, buffer, light, overlay, X);
        setBox(x0 - ROPE_THICKNESS, y0, z0, x0, y1, z1);
        drawRope(pose, buffer, light, overlay, Z);
        setBox(x1, y0, z0, x1 + ROPE_THICKNESS, y1, z1);
        drawRope(pose, buffer, light, overlay, Z);
    }

    /**
     * Sets the box the next {@link #drawBox} or {@link #drawRope} draws. The layer draws on the render thread only, so
     * one box is reused for every face instead of new arrays every frame.
     *
     * @param fromX lowest x
     * @param fromY lowest y
     * @param fromZ lowest z
     * @param toX   highest x
     * @param toY   highest y
     * @param toZ   highest z
     */
    private static void setBox(float fromX, float fromY, float fromZ, float toX, float toY, float toZ) {
        BOX_FROM[X] = fromX;
        BOX_FROM[Y] = fromY;
        BOX_FROM[Z] = fromZ;
        BOX_TO[X] = toX;
        BOX_TO[Y] = toY;
        BOX_TO[Z] = toZ;
    }

    /**
     * Draws the straight rope of the box set by {@link #setBox} as boxes of at most {@link #MAX_ROPE_PIECE} pixels, so
     * the texture strip (two texels per pixel) never runs out; the sides show the rope along the rope, the bottom face
     * (the high end of y in model space) its darker strip, the ends the rope end. The box is cut into the pieces in
     * place.
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param axis    axis the rope runs along
     */
    private static void drawRope(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int axis) {
        float start = BOX_FROM[axis];
        float stop = BOX_TO[axis];

        while (start < stop) {
            float end = Math.min(stop, start + MAX_ROPE_PIECE);

            BOX_FROM[axis] = start;
            BOX_TO[axis] = end;
            drawBox(pose, buffer, light, overlay, Face.ROPE, axis);
            start = end;
        }
    }

    /**
     * Draws a weight like the bola's: a 1 px core centred on the given point, every face with the pixels of the same
     * face of the bola's weight (order north, east, south, west, up, down; model space has y pointing down, so its low
     * y face is the top), and a nub through it along every axis ({@link #drawNub}).
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param x       x of the centre
     * @param y       y of the centre
     * @param z       z of the centre
     */
    private static void drawWeight(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, float x, float y, float z) {
        float half = WEIGHT_SIZE / 2.0F;

        setBox(x - half, y - half, z - half, x + half, y + half, z + half);
        drawBox(pose, buffer, light, overlay, Face.WEIGHT, X);

        for (int axis = X; axis <= Z; axis++) {
            drawNub(pose, buffer, light, overlay, x, y, z, axis);
        }
    }

    /**
     * Draws one nub of a weight: a {@link #NUB_THICKNESS} thick bar {@link #NUB_LENGTH} long along an axis through the
     * centre, its sides with the side pixels of the bola's nub (along the bar), its ends with the end pixel.
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param x       x of the centre of the weight
     * @param y       y of the centre of the weight
     * @param z       z of the centre of the weight
     * @param axis    axis the nub runs along
     */
    private static void drawNub(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, float x, float y, float z, int axis) {
        float halfX = (axis == X ? NUB_LENGTH : NUB_THICKNESS) / 2.0F;
        float halfY = (axis == Y ? NUB_LENGTH : NUB_THICKNESS) / 2.0F;
        float halfZ = (axis == Z ? NUB_LENGTH : NUB_THICKNESS) / 2.0F;

        setBox(x - halfX, y - halfY, z - halfZ, x + halfX, y + halfY, z + halfZ);
        drawBox(pose, buffer, light, overlay, Face.NUB, axis);
    }

    /**
     * Returns the place of a box face in the order of the weight faces in the texture: north, east, south, west, up,
     * down.
     *
     * @param normalAxis axis the face looks along, in model space
     * @param side       0 for the face at the low end of that axis, 1 for the high end
     * @return the index of the face
     */
    private static int weightFace(int normalAxis, int side) {
        return switch (normalAxis) {
            case X -> side == 0 ? 3 : 1;
            case Y -> side == 0 ? 4 : 5;
            default -> side == 0 ? 0 : 2;
        };
    }

    /**
     * Draws the six faces of the box set by {@link #setBox}. On every face the texture u runs along the given axis if
     * the face contains it.
     *
     * @param pose    pose in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param face    what the box is, picking the texture rectangle of each face
     * @param axis    axis the texture u runs along, also the length of a rope or nub
     */
    private static void drawBox(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, Face face, int axis) {
        for (int normalAxis = X; normalAxis <= Z; normalAxis++) {
            for (int side = 0; side < 2; side++) {
                int b = (normalAxis + 1) % 3;
                int c = (normalAxis + 2) % 3;

                if (side == 0) {
                    int swap = b;

                    b = c;
                    c = swap;
                }

                int along = b == axis ? b : c == axis ? c : b;
                int across = along == b ? c : b;

                setRectangle(face, axis, normalAxis, side, (BOX_TO[along] - BOX_FROM[along]) * TEXELS_PER_PIXEL,
                        (BOX_TO[across] - BOX_FROM[across]) * TEXELS_PER_PIXEL);
                drawFace(pose, buffer, light, overlay, normalAxis, side, b, c, along);
            }
        }
    }

    /**
     * Picks the texture rectangle of a box face into {@link #RECTANGLE}: a rope shows its end on the faces across it,
     * its darker strip on its bottom face and the rope on the others; a weight face the same face of the bola's weight;
     * a nub its end pixel on the faces across it and its side pixels on the others.
     *
     * @param face       what the box is
     * @param axis       axis a rope or nub runs along
     * @param normalAxis axis the face looks along
     * @param side       0 for the face at the low end of that axis, 1 for the high end
     * @param width      size of the face along the texture u, in texels
     * @param height     size of the face along the texture v, in texels
     */
    private static void setRectangle(Face face, int axis, int normalAxis, int side, float width, float height) {
        switch (face) {
            case ROPE -> {
                int v = normalAxis == axis ? ROPE_END_V : normalAxis == Y && side == 1 ? ROPE_DOWN_V : ROPE_V;

                setRectangle(0, v, width, v + height);
            }
            case WEIGHT -> {
                float u = weightFace(normalAxis, side) * WEIGHT_FACE_TEXELS;

                setRectangle(u, WEIGHT_V, u + WEIGHT_FACE_TEXELS, WEIGHT_V + WEIGHT_FACE_TEXELS);
            }
            case NUB -> {
                if (normalAxis == axis)
                    setRectangle(NUB_END_U, NUB_V, NUB_END_U + 1, NUB_V + 1);
                else
                    setRectangle(0, NUB_V, NUB_SIDE_TEXELS, NUB_V + 1);
            }
        }
    }

    /**
     * Sets the texture rectangle the next face is drawn with.
     *
     * @param u0 lowest u, in texels
     * @param v0 lowest v, in texels
     * @param u1 highest u, in texels
     * @param v1 highest v, in texels
     */
    private static void setRectangle(float u0, float v0, float u1, float v1) {
        RECTANGLE[0] = u0;
        RECTANGLE[1] = v0;
        RECTANGLE[2] = u1;
        RECTANGLE[3] = v1;
    }

    /**
     * Draws one face of the box set by {@link #setBox} with the rectangle set by {@link #setRectangle}, its corners
     * counter-clockwise seen from outside.
     *
     * @param pose       pose in model pixels
     * @param buffer     vertex buffer
     * @param light      packed light
     * @param overlay    packed overlay
     * @param normalAxis axis the face looks along
     * @param side       0 for the face at the low end of that axis, 1 for the high end
     * @param b          first in-plane axis of the corner order
     * @param c          second in-plane axis of the corner order
     * @param along      in-plane axis the texture u runs along
     */
    private static void drawFace(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, int normalAxis, int side, int b, int c,
                                 int along) {
        float direction = side == 0 ? -1.0F : 1.0F;
        float normalX = normalAxis == X ? direction : 0.0F;
        float normalY = normalAxis == Y ? direction : 0.0F;
        float normalZ = normalAxis == Z ? direction : 0.0F;

        CORNER[normalAxis] = side == 0 ? BOX_FROM[normalAxis] : BOX_TO[normalAxis];

        for (int i = 0; i < 4; i++) {
            boolean highB = i == 1 || i == 2;
            boolean highC = i >= 2;

            CORNER[b] = highB ? BOX_TO[b] : BOX_FROM[b];
            CORNER[c] = highC ? BOX_TO[c] : BOX_FROM[c];

            boolean highU = along == b ? highB : highC;
            boolean highV = along == b ? highC : highB;

            buffer.addVertex(pose, CORNER[X], CORNER[Y], CORNER[Z])
                    .setColor(-1)
                    .setUv((highU ? RECTANGLE[2] : RECTANGLE[0]) / TEXTURE_SIZE, (highV ? RECTANGLE[3] : RECTANGLE[1]) / TEXTURE_SIZE)
                    .setOverlay(overlay)
                    .setLight(light)
                    .setNormal(pose, normalX, normalY, normalZ);
        }
    }

    /**
     * What a box drawn by the layer is, which picks the texture rectangles of its faces.
     */
    private enum Face {
        /**
         * A piece of rope.
         */
        ROPE,
        /**
         * The core of a weight.
         */
        WEIGHT,
        /**
         * A nub through a weight.
         */
        NUB
    }
}
