package dev.artorias.obsidia.siege.client.render.entity.siege.base;

import com.mojang.blaze3d.vertex.SheetedDecalTextureGenerator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import mod.azure.azurelib.model.AzBone;
import mod.azure.azurelib.render.AzRendererPipelineContext;
import mod.azure.azurelib.render.layer.AzRenderLayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.model.ModelBakery;

import java.util.UUID;

/**
 * AzureLib render layer that draws vanilla block breaking cracks over a siege weapon while a player is breaking it.
 *
 * @param <T> siege weapon entity class
 */
public class BreakingCracksLayer<T extends SiegeWeaponEntity> implements AzRenderLayer<UUID, T> {
    /**
     * Creates the layer; one instance serves every weapon of the renderer it is added to.
     */
    public BreakingCracksLayer() {
    }

    /**
     * Prepares nothing.
     *
     * @param context render context of the weapon, unused
     */
    @Override
    public void preRender(AzRendererPipelineContext<UUID, T> context) {
    }

    /**
     * Re-renders the whole model with the crumbling render type of the current destroy stage (0-9). The decal
     * generator projects the crack texture in entity space, the same way vanilla draws cracks on block entities,
     * so the cracks tile once per block regardless of the model's texture layout.
     *
     * @param context render context of the weapon; its synced break stage selects the crack texture
     */
    @Override
    public void render(AzRendererPipelineContext<UUID, T> context) {
        int stage = context.animatable().getBreakStage();

        if (stage < 0)
            return;

        RenderType crumbling = ModelBakery.DESTROY_TYPES.get(Math.min(stage, ModelBakery.DESTROY_TYPES.size() - 1));
        VertexConsumer decal = new SheetedDecalTextureGenerator(context.multiBufferSource().getBuffer(crumbling),
                context.poseStack().last().pose(), context.poseStack().last().normal(), 1.0F);
        RenderType renderType = context.renderType();
        VertexConsumer buffer = context.vertexConsumer();

        context.setRenderType(crumbling);
        context.setVertexConsumer(decal);
        context.rendererPipeline().reRender(context);
        context.setRenderType(renderType);
        context.setVertexConsumer(buffer);
    }

    /**
     * Draws nothing per bone.
     *
     * @param context render context of the weapon, unused
     * @param bone    bone being rendered, unused
     */
    @Override
    public void renderForBone(AzRendererPipelineContext<UUID, T> context, AzBone bone) {
    }
}
