package dev.artorias.obsidia.siege.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.ModelBakery;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoRenderer;
import software.bernie.geckolib.renderer.layer.GeoRenderLayer;

/**
 * GeckoLib render layer that draws vanilla block breaking cracks over a siege weapon while a player is breaking it.
 *
 * @param <T> siege weapon entity class
 */
public class BreakingCracksLayer<T extends SiegeWeaponEntity> extends GeoRenderLayer<T> {
    /**
     * Draws vanilla block cracks over the weapon while a player is breaking it.
     *
     * @param renderer the weapon renderer this layer belongs to
     */
    public BreakingCracksLayer(GeoRenderer<T> renderer) {
        super(renderer);
    }

    /**
     * Re-renders the whole model with the crumbling render type of the current destroy stage (0-9). The decal
     * generator projects the crack texture in entity space, the same way vanilla draws cracks on block entities,
     * so the cracks tile once per block regardless of the model's texture layout.
     *
     * @param poseStack     pose stack of the weapon model
     * @param weapon        weapon being rendered; its synced break stage selects the crack texture
     * @param bakedModel    baked GeckoLib model that is drawn again with the cracks
     * @param renderType    render type of the main pass, unused
     * @param bufferSource  render buffers the crumbling buffer is taken from
     * @param buffer        vertex buffer of the main pass, unused
     * @param partialTick   fraction of the current tick
     * @param packedLight   packed light
     * @param packedOverlay packed overlay
     */
    @Override
    public void render(PoseStack poseStack, T weapon, BakedGeoModel bakedModel, @Nullable RenderType renderType,
                       MultiBufferSource bufferSource, @Nullable VertexConsumer buffer, float partialTick, int packedLight, int packedOverlay) {
        int stage = weapon.getBreakStage();

        if (stage < 0)
            return;

        RenderType crumbling = ModelBakery.DESTROY_TYPES.get(Math.min(stage, ModelBakery.DESTROY_TYPES.size() - 1));
        VertexConsumer decal = new SheetedDecalTextureGenerator(bufferSource.getBuffer(crumbling), poseStack.last(), 1.0F);

        getRenderer().reRender(bakedModel, poseStack, bufferSource, weapon, crumbling, decal, partialTick, packedLight, packedOverlay, -1);
    }
}
