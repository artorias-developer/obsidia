package dev.artorias.obsidia.torture.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.GallowsBlock;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.client.render.entity.EscapePose;
import dev.artorias.obsidia.torture.client.render.entity.GallowsPose;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import java.util.List;
import mod.azure.azurelib.cache.object.GeoCube;
import mod.azure.azurelib.cache.object.GeoQuad;
import mod.azure.azurelib.cache.object.GeoVertex;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.AzLayerRenderer;
import mod.azure.azurelib.render.AzRendererPipelineContext;
import mod.azure.azurelib.render.block.AzBlockEntityModelRenderer;
import mod.azure.azurelib.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.render.block.AzBlockEntityRendererConfig;
import mod.azure.azurelib.render.block.AzBlockEntityRendererPipeline;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * AzureLib renderer of a gallows: the model {@code geo/entity/gallows.geo.json} with the texture
 * {@code textures/entity/gallows.png}, drawn half a block beside the main part, in the middle between the two columns,
 * turned by AzureLib to the facing of the block and animated by {@link GallowsAnimator}. The model is closed and has no
 * see-through texels, so it is drawn with back-face culling. The posts are shown as the block state asks
 * ({@link GallowsBlock#hasLeftPost}, {@link GallowsBlock#hasRightPost}); the noose swings with the hanged body
 * ({@link GallowsBlockEntity#getSwing}), forwards, sideways and twisting. While somebody hangs, the noose is fitted to the head as last drawn
 * ({@link GallowsSeatEntity#setHead}) instead of the modelled loop: a collar of rope around the bottom of the head,
 * tight on it, high on the back of the head and under the chin against the chest in front, the knot behind the neck and the rope from it up behind the head to the beam, all cut from the
 * rope and the knot of the model, the texture of the rope keeping its density.
 */
public class GallowsRenderer extends AzBlockEntityRenderer<GallowsBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/gallows.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/gallows.png");
    private static final float HALF_BLOCK = 0.5F;

    /**
     * Creates the renderer of every gallows.
     */
    public GallowsRenderer() {
        super(AzBlockEntityRendererConfig.<GallowsBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(GallowsAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .setModelRenderer((pipeline, layers) -> new ModelRenderer((AzBlockEntityRendererPipeline<GallowsBlockEntity>) pipeline, layers))
                .build());
    }

    /**
     * Draws the model half a block beside the main part, in the middle between the two columns of the gallows.
     *
     * @param gallows       the gallows
     * @param partialTick   fraction of the current tick
     * @param poseStack     pose stack at the corner of the main part
     * @param source        render buffers
     * @param packedLight   packed light
     * @param packedOverlay packed overlay
     */
    @Override
    public void render(@NotNull GallowsBlockEntity gallows, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource source,
                       int packedLight, int packedOverlay) {
        Direction left = gallows.getBlockState().getValue(GallowsBlock.FACING).getClockWise();

        poseStack.pushPose();
        poseStack.translate(-left.getStepX() * HALF_BLOCK, 0.0F, -left.getStepZ() * HALF_BLOCK);
        super.render(gallows, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }

    /**
     * Model renderer of a gallows: shows the posts, swings the noose and fits it to a hanged head.
     */
    private static final class ModelRenderer extends AzBlockEntityModelRenderer<GallowsBlockEntity> {
        private static final float PIXEL = (float) (1.0 / ModelUnits.PIXELS_PER_BLOCK);
        private static final float BEAM_BOTTOM = 60.0F * PIXEL;
        private static final float STOOL_TOP = (float) GallowsSeatEntity.STOOL_TOP;
        private static final float ROPE = PIXEL;
        private static final float ROPE_LENGTH = 13.0F * PIXEL;
        private static final float ROPE_TOP = 60.0F * PIXEL;
        private static final float KNOT_WIDTH = 2.0F * PIXEL;
        private static final float KNOT_HEIGHT = 3.0F * PIXEL;
        private static final float KNOT_MIDDLE = 45.5F * PIXEL;
        private static final float KNOT_BELOW_COLLAR = 0.25F * PIXEL;
        private static final float CLEARANCE = 0.0F;
        private static final float GROW = 0.025F * PIXEL;
        private static final float HIDDEN_END = 0.5F * PIXEL;
        private static final float END_TOLERANCE = 1.0E-5F;
        private static final int ROPE_CUBE = 0;
        private static final int KNOT_CUBE = 1;
        private static final int QUAD_CORNERS = 4;
        private static final String LEFT_POST_BONE = "left_post";
        private static final String RIGHT_POST_BONE = "right_post";
        private static final String NOOSE_BONE = "noose";
        private static final Vector3f DOWN = new Vector3f(0.0F, -1.0F, 0.0F);

        private final Quaternionf turn = new Quaternionf();
        private final Vector3f direction = new Vector3f();
        private final Vector3f corner = new Vector3f();
        private final Vector3f swing = new Vector3f();
        @Nullable
        private AzBakedModel bonesModel;
        @Nullable
        private AzBone leftPost;
        @Nullable
        private AzBone rightPost;
        @Nullable
        private AzBone noose;
        @Nullable
        private GallowsSeatEntity hanged;
        @Nullable
        private AzRendererPipelineContext<Long, GallowsBlockEntity> context;
        private float cut = 1.0F;

        /**
         * Creates the model renderer.
         *
         * @param pipeline render pipeline of the gallows renderer
         * @param layers   layer renderer of the pipeline
         */
        private ModelRenderer(AzBlockEntityRendererPipeline<GallowsBlockEntity> pipeline, AzLayerRenderer<Long, GallowsBlockEntity> layers) {
            super(pipeline, layers);
        }

        /**
         * Renders the model after showing the posts of this gallows, turning the noose by the swing and finding the
         * hanged prisoner, if any.
         *
         * @param context    render context of the gallows
         * @param isReRender whether a layer draws the model again
         */
        @Override
        public void render(AzRendererPipelineContext<Long, GallowsBlockEntity> context, boolean isReRender) {
            GallowsBlockEntity gallows = context.animatable();
            BlockState state = gallows.getBlockState();

            findBones(context.bakedModel());

            if (this.leftPost != null)
                this.leftPost.setHidden(!GallowsBlock.hasLeftPost(state));

            if (this.rightPost != null)
                this.rightPost.setHidden(!GallowsBlock.hasRightPost(state));

            GallowsSeatEntity seat = gallows.getSeat();

            this.hanged = !state.getValue(GallowsBlock.OPEN) && seat != null && !seat.isRemoved() && seat.isVehicle() ? seat : null;

            if (this.noose != null) {
                gallows.getSwing(context.partialTick(), this.hanged != null && this.hanged.getFirstPassenger() instanceof LivingEntity prisoner ? prisoner : null, this.swing);
                this.noose.setRotX(this.swing.x);
                this.noose.setRotY(this.swing.y);
                this.noose.setRotZ(this.swing.z);
            }
            this.context = context;

            try {
                super.render(context, isReRender);
            } finally {
                this.context = null;
            }
        }

        /**
         * Finds the bones of the posts and the noose, once per baked model.
         *
         * @param model baked model
         */
        private void findBones(AzBakedModel model) {
            if (model == this.bonesModel)
                return;

            this.bonesModel = model;
            this.leftPost = model.getBoneOrNull(LEFT_POST_BONE);
            this.rightPost = model.getBoneOrNull(RIGHT_POST_BONE);
            this.noose = model.getBoneOrNull(NOOSE_BONE);
        }

        /**
         * Draws the noose of a hanged prisoner fitted to its head, turned with it around the neck
         * ({@link GallowsPose#getHeadTurn}), instead of its modelled cubes; every other bone is
         * drawn by AzureLib.
         *
         * @param poseStack     pose stack of the bone, the one of the context
         * @param bone          bone whose cubes are drawn next
         * @param bufferSource  buffer source of the pass, unused
         * @param buffer        vertex consumer of the pass, unused
         * @param partialTick   fraction of the current tick
         * @param packedLight   packed light of the gallows, unused
         * @param packedOverlay packed overlay of the gallows, unused
         * @param red           red tint of the gallows, unused
         * @param green         green tint of the gallows, unused
         * @param blue          blue tint of the gallows, unused
         * @param alpha         opacity of the gallows, unused
         * @return true for a fitted noose, which AzureLib then does not draw
         */
        @Override
        public boolean boneRenderOverride(PoseStack poseStack, AzBone bone, MultiBufferSource bufferSource, VertexConsumer buffer,
                                          float partialTick, int packedLight, int packedOverlay, float red, float green,
                                          float blue, float alpha) {
            GallowsSeatEntity seat = this.hanged;
            AzRendererPipelineContext<Long, GallowsBlockEntity> context = this.context;

            if (bone != this.noose || seat == null || context == null || bone.isHidden() || bone.getCubes().size() <= KNOT_CUBE)
                return false;

            poseStack.pushPose();

            if (seat.getFirstPassenger() instanceof LivingEntity prisoner)
                poseStack.mulPose(this.turn.rotationY(-GallowsPose.getHeadTurn(context.animatable(), prisoner, partialTick)));

            renderFittedNoose(context, bone.getCubes().get(ROPE_CUBE), bone.getCubes().get(KNOT_CUBE), seat, EscapePose.getNoosePull(seat, partialTick) * PIXEL);
            poseStack.popPose();
            return true;
        }

        /**
         * Draws the noose around the head of a hanged prisoner: four ropes as a collar tight around the bottom of the
         * head, the back one at the bottom of the head, the front one lower, under the chin against the chest, the side
         * ones slanting between them, overlapping at the corners (the side ropes a little thicker, so no faces lie in
         * one plane), the knot behind the neck and the rope from the knot straight up behind the head to over its top, from
         * there into the beam, so it never passes through the head. The rope over the head and the one behind it meet
         * at the bend with their outer edges in one point, each reaching past the bend by half its thickness times the
         * tangent of half the turn; the one behind is a little wider across, so their overlap shares no face plane. The
         * rope and the knot are the cubes of the model, moved, turned and cut to length; the ends of the rope keep their
         * faces, so no slit opens at a joint.
         *
         * @param context render context of the gallows
         * @param rope    the rope cube of the noose
         * @param knot    the knot cube of the noose
         * @param seat    seat of the hanged prisoner
         * @param pull    how far the prisoner pulls the front rope off its neck, in blocks
         */
        private void renderFittedNoose(AzRendererPipelineContext<Long, GallowsBlockEntity> context, GeoCube rope, GeoCube knot,
                                       GallowsSeatEntity seat, float pull) {
            float neck = STOOL_TOP + seat.getNeck();
            float middle = neck + ROPE / 2.0F;
            float half = Math.max(-seat.getHeadLeft(), seat.getHeadRight()) + CLEARANCE;
            float back = seat.getHeadBack() + CLEARANCE;
            float outerHalf = half + ROPE;
            float outerBack = back + ROPE;
            float chin = neck - ROPE / 2.0F;
            float frontRope = seat.getBodyFront() - CLEARANCE - ROPE / 2.0F - pull;
            float backRope = back + ROPE / 2.0F;
            float sideRope = half + ROPE / 2.0F;

            float grown = 1.0F + 2.0F * GROW / ROPE;

            drawRope(context, rope, -outerHalf, chin, frontRope, outerHalf, chin, frontRope, 1.0F, 1.0F);
            drawRope(context, rope, -outerHalf, middle, backRope, outerHalf, middle, backRope, 1.0F, 1.0F);
            drawRope(context, rope, -sideRope, chin, frontRope - ROPE / 2.0F, -sideRope, middle, outerBack, grown, grown);
            drawRope(context, rope, sideRope, chin, frontRope - ROPE / 2.0F, sideRope, middle, outerBack, grown, grown);

            float knotBottom = neck - KNOT_BELOW_COLLAR;
            float knotTop = knotBottom + KNOT_HEIGHT;
            PoseStack poseStack = context.poseStack();

            poseStack.pushPose();
            poseStack.translate(0.0F, (knotBottom + knotTop) / 2.0F, backRope);
            poseStack.scale(1.0F + 2.0F * GROW / KNOT_WIDTH, 1.0F + 2.0F * GROW / KNOT_HEIGHT, 1.0F + 2.0F * GROW / KNOT_WIDTH);
            poseStack.translate(0.0F, -KNOT_MIDDLE, 0.0F);
            super.renderCube(context, knot);
            poseStack.popPose();

            float bend = Math.max(knotTop, STOOL_TOP + seat.getHeadTop() + CLEARANCE);
            float top = BEAM_BOTTOM + HIDDEN_END;
            float fall = top - bend;
            float slant = (float) Math.sqrt(fall * fall + backRope * backRope);
            float miter = slant < END_TOLERANCE ? 0.0F : ROPE / 2.0F * (float) Math.tan(Math.acos(fall / slant) / 2.0);
            float along = slant < END_TOLERANCE ? 0.0F : miter / slant;

            drawRope(context, rope, 0.0F, top, 0.0F, 0.0F, bend - fall * along, backRope * (1.0F + along), 1.0F, 1.0F);
            drawRope(context, rope, 0.0F, bend + miter, backRope, 0.0F, knotTop - HIDDEN_END, backRope, grown, 1.0F);
        }

        /**
         * Draws a straight rope between two points in the space of the bone out of the rope cube of the model: whole
         * cubes one after the other and a last one cut to the rest of the length, each turned from hanging down to the
         * way of the rope. The texture of a cut cube keeps its density: its side faces show only the part of the
         * texture as long as the cube is now, counted from its upper end ({@link #createVerticesOfQuad}).
         *
         * @param context render context of the gallows
         * @param rope    the rope cube of the noose
         * @param x0      X of the start, in blocks
         * @param y0      Y of the start
         * @param z0      Z of the start
         * @param x1      X of the end
         * @param y1      Y of the end
         * @param z1      Z of the end
         * @param thickX  how much thicker than modelled the rope is drawn along the X of the turned cube, which stays X
         *                for a rope running in a plane across X
         * @param thickZ  how much thicker than modelled the rope is drawn along the Z of the turned cube
         */
        private void drawRope(AzRendererPipelineContext<Long, GallowsBlockEntity> context, GeoCube rope, float x0, float y0, float z0,
                              float x1, float y1, float z1, float thickX, float thickZ) {
            this.direction.set(x1 - x0, y1 - y0, z1 - z0);

            float length = this.direction.length();

            if (length < END_TOLERANCE)
                return;

            this.direction.div(length);
            this.turn.rotationTo(DOWN, this.direction);

            PoseStack poseStack = context.poseStack();

            for (float done = 0.0F; done < length - END_TOLERANCE; done += ROPE_LENGTH) {
                float piece = Math.min(ROPE_LENGTH, length - done);

                poseStack.pushPose();
                poseStack.translate(x0 + this.direction.x * done, y0 + this.direction.y * done, z0 + this.direction.z * done);
                poseStack.mulPose(this.turn);
                poseStack.scale(thickX, piece / ROPE_LENGTH, thickZ);
                poseStack.translate(0.0F, -ROPE_TOP, 0.0F);
                this.cut = piece / ROPE_LENGTH;
                super.renderCube(context, rope);
                this.cut = 1.0F;
                poseStack.popPose();
            }
        }

        /**
         * Writes a quad; a side face of a rope cut shorter takes the part of its texture from the upper end on, as long
         * as the cut rope.
         *
         * @param context   render context of the gallows
         * @param quad      quad of a cube
         * @param poseState pose of the cube
         * @param normal    normal of the quad in the pose
         */
        @Override
        protected void createVerticesOfQuad(AzRendererPipelineContext<Long, GallowsBlockEntity> context, GeoQuad quad, Matrix4f poseState,
                                            Vector3f normal) {
            GeoVertex[] vertices = quad.vertices();

            if (this.cut == 1.0F || context.getTextureOverride() != null || vertices.length != QUAD_CORNERS) {
                super.createVerticesOfQuad(context, quad, poseState, normal);
                return;
            }

            VertexConsumer buffer = context.vertexConsumer();
            float red = context.red();
            float green = context.green();
            float blue = context.blue();
            float alpha = context.alpha();
            int overlay = context.packedOverlay();
            int light = context.packedLight();

            for (int i = 0; i < QUAD_CORNERS; i++) {
                GeoVertex vertex = vertices[i];
                float u = vertex.texU(), v = vertex.texV();

                if (Math.abs(vertex.position().y() - ROPE_TOP) > END_TOLERANCE) {
                    GeoVertex top = findTop(vertices, i);

                    if (top != null) {
                        u = top.texU() + (u - top.texU()) * this.cut;
                        v = top.texV() + (v - top.texV()) * this.cut;
                    }
                }

                Vector3f position = poseState.transformPosition(vertex.position(), this.corner);
                buffer.vertex(position.x, position.y, position.z, red, green, blue, alpha, u, v, overlay, light, normal.x, normal.y,
                        normal.z);
            }
        }

        /**
         * Returns the neighbour of a corner of a side face of the rope that lies at its upper end.
         *
         * @param vertices corners of the face
         * @param index    index of the corner at the lower end
         * @return the neighbour, or {@code null} for an end face
         */
        private static @Nullable GeoVertex findTop(GeoVertex[] vertices, int index) {
            GeoVertex next = vertices[(index + 1) % QUAD_CORNERS];

            if (Math.abs(next.position().y() - ROPE_TOP) <= END_TOLERANCE)
                return next;

            GeoVertex previous = vertices[(index + QUAD_CORNERS - 1) % QUAD_CORNERS];

            return Math.abs(previous.position().y() - ROPE_TOP) <= END_TOLERANCE ? previous : null;
        }
    }
}
