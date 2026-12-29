package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import mod.azure.azurelib.common.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.common.render.block.AzBlockEntityRendererConfig;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * AzureLib renderer of a cage: the model {@code geo/entity/cage.geo.json} with the texture
 * {@code textures/entity/cage.png}, turned by AzureLib to the facing of the block and animated by {@link CageAnimator}.
 * The model is closed and has no see-through texels, so it is drawn with back-face culling.
 */
public class CageRenderer extends AzBlockEntityRenderer<CageBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/cage.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/cage.png");

    /**
     * Creates the renderer of every cage.
     */
    public CageRenderer() {
        super(AzBlockEntityRendererConfig.<CageBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(CageAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .build());
    }
}
