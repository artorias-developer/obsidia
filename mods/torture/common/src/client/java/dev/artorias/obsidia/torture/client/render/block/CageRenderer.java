package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.CageBlock;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import mod.azure.azurelib.common.render.AzLayerRenderer;
import mod.azure.azurelib.common.render.AzRendererPipelineContext;
import mod.azure.azurelib.common.render.block.AzBlockEntityModelRenderer;
import mod.azure.azurelib.common.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.common.render.block.AzBlockEntityRendererConfig;
import mod.azure.azurelib.common.render.block.AzBlockEntityRendererPipeline;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * AzureLib renderer of a cage: the model {@code geo/entity/cage.geo.json} with the texture
 * {@code textures/entity/cage.png}, turned by AzureLib to the facing of the block and animated by {@link CageAnimator}.
 * The model is closed and has no see-through texels, so it is drawn with back-face culling. The eye on the roof is
 * shown only while the cage hangs on a chain ({@link CageBlock#HANGING} of its top part).
 */
public class CageRenderer extends AzBlockEntityRenderer<CageBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/cage.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/cage.png");
    private static final String EYE_BONE = "eye";

    /**
     * Creates the renderer of every cage.
     */
    public CageRenderer() {
        super(AzBlockEntityRendererConfig.<CageBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(CageAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .setModelRenderer((pipeline, layers) -> new ModelRenderer((AzBlockEntityRendererPipeline<CageBlockEntity>) pipeline, layers))
                .build());
    }

    /**
     * Model renderer of a cage: shows the eye on the roof only while the cage hangs.
     */
    private static final class ModelRenderer extends AzBlockEntityModelRenderer<CageBlockEntity> {
        @Nullable
        private AzBakedModel bonesModel;
        @Nullable
        private AzBone eye;

        /**
         * Creates the model renderer.
         *
         * @param pipeline render pipeline of the cage renderer
         * @param layers   layer renderer of the pipeline
         */
        private ModelRenderer(AzBlockEntityRendererPipeline<CageBlockEntity> pipeline, AzLayerRenderer<Long, CageBlockEntity> layers) {
            super(pipeline, layers);
        }

        /**
         * Renders the model after showing or hiding the eye by the top part of the cage.
         *
         * @param context    render context of the cage
         * @param isReRender whether a layer draws the model again
         */
        @Override
        public void render(AzRendererPipelineContext<Long, CageBlockEntity> context, boolean isReRender) {
            AzBakedModel model = context.bakedModel();

            if (model != this.bonesModel) {
                this.bonesModel = model;
                this.eye = model.getBoneOrNull(EYE_BONE);
            }

            if (this.eye != null)
                this.eye.setHidden(!isHanging(context.animatable()));

            super.render(context, isReRender);
        }

        /**
         * Tells whether the top part of a cage hangs on a chain.
         *
         * @param cage block entity of the lower part
         * @return true when the top part is a cage part with {@link CageBlock#HANGING}
         */
        private static boolean isHanging(CageBlockEntity cage) {
            Level level = cage.getLevel();

            if (level == null)
                return false;

            BlockState top = level.getBlockState(cage.getBlockPos().above(CageBlock.HEIGHT - 1));

            return top.hasProperty(CageBlock.HANGING) && top.getBlock() instanceof CageBlock && top.getValue(CageBlock.HANGING);
        }
    }
}
