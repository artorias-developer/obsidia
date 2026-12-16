package dev.artorias.obsidia.torture.client.render.block;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.PilloryBlock;
import dev.artorias.obsidia.torture.block.entity.PilloryBlockEntity;
import mod.azure.azurelib.common.render.block.AzBlockEntityRenderer;
import mod.azure.azurelib.common.render.block.AzBlockEntityRendererConfig;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;

/**
 * AzureLib renderer of a pillory: the model {@code geo/entity/pillory.geo.json} with the texture
 * {@code textures/entity/pillory.png}, turned by AzureLib to the facing of the block and animated by
 * {@link PilloryAnimator}. The model is closed and has no see-through texels, so it is drawn with back-face culling.
 */
public class PilloryRenderer extends AzBlockEntityRenderer<PilloryBlockEntity> {
    private static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/pillory.geo.json");
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/pillory.png");
    private static final float HALF_BLOCK = 0.5F;

    /**
     * Creates the renderer of every pillory.
     */
    public PilloryRenderer() {
        super(AzBlockEntityRendererConfig.<PilloryBlockEntity>builder(MODEL, TEXTURE)
                .setAnimatorProvider(PilloryAnimator::new)
                .setRenderType(RenderType.entityCutout(TEXTURE))
                .build());
    }

    /**
     * Draws the model half a block beside the main part, in the middle between the two columns of the pillory.
     *
     * @param pillory       the pillory
     * @param partialTick   fraction of the current tick
     * @param poseStack     pose stack at the corner of the main part
     * @param source        render buffers
     * @param packedLight   packed light
     * @param packedOverlay packed overlay
     */
    @Override
    public void render(@NotNull PilloryBlockEntity pillory, float partialTick, @NotNull PoseStack poseStack, @NotNull MultiBufferSource source,
                       int packedLight, int packedOverlay) {
        Direction right = pillory.getBlockState().getValue(PilloryBlock.FACING).getClockWise();

        poseStack.pushPose();
        poseStack.translate(right.getStepX() * HALF_BLOCK, 0.0F, right.getStepZ() * HALF_BLOCK);
        super.render(pillory, partialTick, poseStack, source, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
