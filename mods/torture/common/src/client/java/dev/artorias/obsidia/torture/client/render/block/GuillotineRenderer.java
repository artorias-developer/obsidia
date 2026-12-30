package dev.artorias.obsidia.torture.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.client.render.RopeTextures;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
import mod.azure.azurelib.cache.object.GeoCube;
import mod.azure.azurelib.cache.object.GeoQuad;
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
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;

/**
 * AzureLib renderer of a guillotine: the model {@code geo/entity/guillotine.geo.json} with the texture
 * {@code textures/entity/guillotine.png}, drawn on the main part, turned by AzureLib to the facing of the block and
 * animated by {@link GuillotineAnimator}. The model is closed and has no see-through texels, so it is drawn with
 * back-face culling. The {@code rope}, shortened while the blade rises, keeps the density of its texture, held at the
 * weight of the blade; the texture of the {@code winch_rope} runs towards the winch while it turns, see
 * {@link RopeTextures}. The bone {@code straps}, the straps around the empty bench, is hidden while a prisoner is held, who
 * wears them then ({@code PrisonStrapLayer}).
 */
public class GuillotineRenderer extends AzBlockEntityRenderer<GuillotineBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/guillotine.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/guillotine.png");
    private static final List<RopeTextures.ScaledRope> SCALED_ROPES = List.of(new RopeTextures.ScaledRope("rope", false));
    private static final float BLADE_TRAVEL_PIXELS = 22.0F;
    private static final float WINCH_TURNS = 2.5F;
    private static final float WINCH_ROPE_PERIOD_PIXELS = 2.0F;
    private static final List<RopeTextures.RunningRope> RUNNING_ROPES = List.of(new RopeTextures.RunningRope("winch_rope", "winch",
            Direction.Axis.Z, BLADE_TRAVEL_PIXELS / (WINCH_TURNS * Mth.TWO_PI), WINCH_ROPE_PERIOD_PIXELS));

    /**
     * Creates the renderer of every guillotine.
     */
    public GuillotineRenderer() {
        super(AzBlockEntityRendererConfig.<GuillotineBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(GuillotineAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .setModelRenderer((pipeline, layers) -> new ModelRenderer((AzBlockEntityRendererPipeline<GuillotineBlockEntity>) pipeline, layers))
                .build());
    }

    /**
     * Model renderer of a guillotine, whose ropes keep the density of their texture while they move.
     */
    private static final class ModelRenderer extends AzBlockEntityModelRenderer<GuillotineBlockEntity> {
        private final RopeTextures ropes = new RopeTextures(SCALED_ROPES, RUNNING_ROPES);

        /**
         * Creates the model renderer.
         *
         * @param pipeline render pipeline of the guillotine renderer
         * @param layers   layer renderer of the pipeline
         */
        private ModelRenderer(AzBlockEntityRendererPipeline<GuillotineBlockEntity> pipeline, AzLayerRenderer<Long, GuillotineBlockEntity> layers) {
            super(pipeline, layers);
        }

        /**
         * Renders the model, starting the rope handling of the pass and showing the straps of an empty bench first.
         *
         * @param context    render context of the guillotine
         * @param isReRender whether a layer draws the model again
         */
        @Override
        public void render(AzRendererPipelineContext<Long, GuillotineBlockEntity> context, boolean isReRender) {
            if (this.blockEntityRendererPipeline.getRenderer().getAnimator() instanceof GuillotineAnimator animator)
                animator.getStraps().update(context.bakedModel(), context.animatable());

            this.ropes.begin(context.bakedModel());
            super.render(context, isReRender);
        }

        /**
         * Prepares the texture of a rope bone before AzureLib draws its cubes; draws nothing itself.
         *
         * @param poseStack     pose stack of the bone, unused
         * @param bone          bone whose cubes are drawn next
         * @param bufferSource  buffer source of the pass, unused
         * @param buffer        vertex consumer of the pass, unused
         * @param partialTick   fraction of the current tick, unused
         * @param packedLight   packed light of the guillotine, unused
         * @param packedOverlay packed overlay of the guillotine, unused
         * @param red           red tint of the guillotine, unused
         * @param green         green tint of the guillotine, unused
         * @param blue          blue tint of the guillotine, unused
         * @param alpha         opacity of the guillotine, unused
         * @return false, AzureLib draws the cubes of the bone
         */
        @Override
        public boolean boneRenderOverride(PoseStack poseStack, AzBone bone, MultiBufferSource bufferSource, VertexConsumer buffer,
                                          float partialTick, int packedLight, int packedOverlay, float red, float green,
                                          float blue, float alpha) {
            this.ropes.prepareBone(bone);
            return false;
        }

        /**
         * Renders the child bones of a bone, ending the texture handling of a rope bone first.
         *
         * @param context    render context of the guillotine
         * @param bone       bone whose children are drawn
         * @param isReRender whether a layer draws the model again
         */
        @Override
        protected void renderChildBones(AzRendererPipelineContext<Long, GuillotineBlockEntity> context, AzBone bone, boolean isReRender) {
            this.ropes.endBone();
            super.renderChildBones(context, bone, isReRender);
        }

        /**
         * Renders a cube, letting the ropes prepare it first.
         *
         * @param context render context of the guillotine
         * @param cube    cube of a bone
         */
        @Override
        protected void renderCube(AzRendererPipelineContext<Long, GuillotineBlockEntity> context, GeoCube cube) {
            this.ropes.prepareCube(cube);
            super.renderCube(context, cube);
        }

        /**
         * Writes a quad, a side face of the rope with its texture coordinates moved.
         *
         * @param context   render context of the guillotine
         * @param quad      quad of a cube
         * @param poseState pose of the cube
         * @param normal    normal of the quad in the pose
         */
        @Override
        protected void createVerticesOfQuad(AzRendererPipelineContext<Long, GuillotineBlockEntity> context, GeoQuad quad, Matrix4f poseState,
                                            Vector3f normal) {
            if (!this.ropes.writeQuad(context, quad, poseState, normal))
                super.createVerticesOfQuad(context, quad, poseState, normal);
        }
    }
}
