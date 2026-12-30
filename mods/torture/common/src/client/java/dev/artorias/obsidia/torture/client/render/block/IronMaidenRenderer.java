package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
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

/**
 * AzureLib renderer of an iron maiden: the model {@code geo/entity/iron_maiden.geo.json} with the texture
 * {@code textures/entity/iron_maiden.png}, turned by AzureLib to the facing of the block and animated by
 * {@link IronMaidenAnimator}. The model is closed and has no see-through texels, so it is drawn with back-face culling. Its bone
 * {@code straps}, the straps hanging on the back wall, is hidden while a prisoner is held, who wears them then
 * ({@code PrisonStrapLayer}).
 */
public class IronMaidenRenderer extends AzBlockEntityRenderer<IronMaidenBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/iron_maiden.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/iron_maiden.png");
    private static final String STRAPS_BONE = "straps";

    /**
     * Creates the renderer of every iron maiden.
     */
    public IronMaidenRenderer() {
        super(AzBlockEntityRendererConfig.<IronMaidenBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(IronMaidenAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .setModelRenderer((pipeline, layers) -> new ModelRenderer((AzBlockEntityRendererPipeline<IronMaidenBlockEntity>) pipeline, layers))
                .build());
    }

    /**
     * Shows or hides the bone {@code straps} of the model drawn next. An animated block entity is drawn from its own copy of
     * the baked model, made by AzureLib at its first frame, so the bone must be taken from the model of the render context: one
     * from the cache would leave every block as it was first seen.
     *
     * @param model  model of the render context
     * @param prison the drawn block, whose prisoner wears the straps ({@code PrisonStrapLayer})
     */
    static void showStraps(AzBakedModel model, PrisonBlockEntity prison) {
        AzBone straps = model.getBoneOrNull(STRAPS_BONE);

        if (straps != null)
            straps.setHidden(prison.isOccupied());
    }

    /**
     * Model renderer of an iron maiden, which shows its own straps only while nobody is held in it.
     */
    private static final class ModelRenderer extends AzBlockEntityModelRenderer<IronMaidenBlockEntity> {
        /**
         * Creates the model renderer.
         *
         * @param pipeline render pipeline of the iron maiden renderer
         * @param layers   layer renderer of the pipeline
         */
        private ModelRenderer(AzBlockEntityRendererPipeline<IronMaidenBlockEntity> pipeline, AzLayerRenderer<Long, IronMaidenBlockEntity> layers) {
            super(pipeline, layers);
        }

        /**
         * Renders the model after showing or hiding the straps.
         *
         * @param context    render context of the iron maiden
         * @param isReRender whether a layer draws the model again
         */
        @Override
        public void render(AzRendererPipelineContext<Long, IronMaidenBlockEntity> context, boolean isReRender) {
            showStraps(context.bakedModel(), context.animatable());
            super.render(context, isReRender);
        }
    }
}
