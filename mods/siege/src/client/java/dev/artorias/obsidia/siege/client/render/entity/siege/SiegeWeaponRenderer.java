package dev.artorias.obsidia.siege.client.render.entity.siege;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponProperties;
import mod.azure.azurelib.common.render.AzLayerRenderer;
import mod.azure.azurelib.common.render.AzRendererPipeline;
import mod.azure.azurelib.common.render.entity.AzEntityModelRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import mod.azure.azurelib.common.render.entity.AzEntityRendererPipeline;
import mod.azure.azurelib.common.render.entity.AzEntityRendererPipelineContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.UUID;

/**
 * AzureLib renderer shared by all siege weapons: the model is animated by {@link SiegeWeaponAnimator}, turned to the
 * weapon's own yaw, flashes red when hurt, and has layers for the loaded ammo and the breaking cracks.
 *
 * @param <T> siege weapon entity class
 */
public class SiegeWeaponRenderer<T extends SiegeWeaponEntity> extends AzEntityRenderer<T> {
    /**
     * AzureLib renderer for a siege weapon with the model {@code geo/entity/<name>.geo.json} and the texture
     * {@code textures/entity/<name>.png}, the bones turned by the aim of its properties, {@link LoadedAmmoLayer} for
     * the loaded ammo and {@link BreakingCracksLayer} for breaking cracks.
     *
     * @param context         renderer provider context supplied by vanilla
     * @param properties      tuning of the weapon: its asset name and the bones turned by the aim
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with back-face culling, needed when it has zero-thickness
     *                        planes whose opposite faces lie in the same plane: AzureLib's default no-cull render type
     *                        draws both coplanar faces everywhere, so they z-fight and flicker; with culling each face
     *                        is only drawn from its own side
     * @param wheelBones      bones turned by the wheel angle while the weapon rolls
     */
    public SiegeWeaponRenderer(EntityRendererProvider.Context context, SiegeWeaponProperties properties, float shadowRadius,
                               boolean backFaceCulling, String... wheelBones) {
        super(config(properties, shadowRadius, backFaceCulling, wheelBones), context);
    }

    /**
     * Builds the renderer configuration of a weapon.
     *
     * @param <T>             siege weapon entity class
     * @param properties      tuning of the weapon
     * @param shadowRadius    radius of the entity shadow, in blocks
     * @param backFaceCulling whether to draw the model with the cutout render type with back-face culling
     * @param wheelBones      bones turned by the wheel angle
     * @return the configuration
     */
    private static <T extends SiegeWeaponEntity> AzEntityRendererConfig<T> config(SiegeWeaponProperties properties, float shadowRadius,
                                                                               boolean backFaceCulling, String... wheelBones) {
        ResourceLocation model = ObsidiaSiege.REGISTRAR.id("geo/entity/" + properties.name() + ".geo.json");
        ResourceLocation texture = ObsidiaSiege.REGISTRAR.id("textures/entity/" + properties.name() + ".png");
        AzEntityRendererConfig.Builder<T> builder = AzEntityRendererConfig.<T>builder(model, texture)
                .setAnimatorProvider(() -> new SiegeWeaponAnimator<>(properties, wheelBones))
                .setShadowRadius(shadowRadius)
                .setModelRenderer((pipeline, layers) -> new ModelRenderer<>((AzEntityRendererPipeline<T>) pipeline, layers))
                .setPipelineContext(PipelineContext::new)
                .addRenderLayer(new LoadedAmmoLayer<>())
                .addRenderLayer(new BreakingCracksLayer<>());

        if (backFaceCulling)
            builder.setRenderType(RenderType.entityCutout(texture));

        return builder.build();
    }

    /**
     * Model renderer of a weapon: AzureLib turns entities that are not living by their yaw of the current tick, so
     * the model would jump between ticks while the weapon turns; the weapon's yaw interpolated between ticks is used
     * instead, so the base turns smoothly to where it was placed.
     *
     * @param <T> siege weapon entity class
     */
    private static final class ModelRenderer<T extends SiegeWeaponEntity> extends AzEntityModelRenderer<T> {
        /**
         * Creates the model renderer.
         *
         * @param pipeline render pipeline of the weapon renderer
         * @param layers   layer renderer of the pipeline
         */
        private ModelRenderer(AzEntityRendererPipeline<T> pipeline, AzLayerRenderer<UUID, T> layers) {
            super(pipeline, layers);
        }

        /**
         * Turns the model by the weapon's yaw interpolated between ticks.
         *
         * @param weapon      weapon being rendered
         * @param poseStack   pose stack the rotation is applied to
         * @param ageInTicks  entity age in ticks, passed through
         * @param rotationYaw yaw computed by AzureLib, ignored
         * @param partialTick fraction of the current tick, used to interpolate the yaw
         * @param nativeScale model scale, passed through
         */
        @Override
        protected void applyRotations(T weapon, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
            super.applyRotations(weapon, poseStack, ageInTicks, weapon.getViewYRot(partialTick), partialTick, nativeScale);
        }
    }

    /**
     * Pipeline context of a weapon: AzureLib only tints living entities red when hurt. The weapon flashes red after
     * taking damage like a mob, except for its own gunner, who sees the weapon's hearts instead; other players always
     * see the flash. A dying weapon is red for everyone until it vanishes.
     *
     * @param <T> siege weapon entity class
     */
    private static final class PipelineContext<T extends SiegeWeaponEntity> extends AzEntityRendererPipelineContext<T> {
        /**
         * Creates the context.
         *
         * @param pipeline render pipeline of the weapon renderer
         */
        private PipelineContext(AzRendererPipeline<UUID, T> pipeline) {
            super(pipeline);
        }

        /**
         * Returns the overlay of the weapon.
         *
         * @param weapon      weapon being rendered
         * @param u           overlay u coordinate supplied by AzureLib
         * @param partialTick fraction of the current tick, unused
         * @return the packed overlay with the red hurt tint while flashing or dying, no overlay otherwise
         */
        @Override
        public int getPackedOverlay(T weapon, float u, float partialTick) {
            if (weapon.isDying() || weapon.isHurtFlashing() && !weapon.hasPassenger(Minecraft.getInstance().player))
                return OverlayTexture.pack(OverlayTexture.u(u), OverlayTexture.v(true));

            return OverlayTexture.NO_OVERLAY;
        }
    }
}
