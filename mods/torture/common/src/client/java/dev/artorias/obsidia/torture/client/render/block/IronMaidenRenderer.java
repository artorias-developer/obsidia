package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import mod.azure.azurelib.common.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.common.render.block.AzBlockEntityRendererConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * AzureLib renderer of an iron maiden: the model {@code geo/entity/iron_maiden.geo.json} with the texture
 * {@code textures/entity/iron_maiden.png}, turned by AzureLib to the facing of the block and animated by
 * {@link IronMaidenAnimator}. The model is closed and has no see-through texels, so it is drawn with back-face culling.
 */
public class IronMaidenRenderer extends AzBlockEntityRenderer<IronMaidenBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/iron_maiden.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/iron_maiden.png");

    /**
     * Creates the renderer of every iron maiden.
     */
    public IronMaidenRenderer() {
        super(AzBlockEntityRendererConfig.<IronMaidenBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(IronMaidenAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .build());
    }
}
