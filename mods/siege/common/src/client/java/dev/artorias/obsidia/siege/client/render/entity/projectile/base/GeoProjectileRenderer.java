package dev.artorias.obsidia.siege.client.render.entity.projectile.base;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.base.SiegeProjectileEntity;
import mod.azure.azurelib.common.animation.AzAnimator;
import mod.azure.azurelib.common.render.AzLayerRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityModelRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRenderer;
import mod.azure.azurelib.common.render.entity.AzEntityRendererConfig;
import mod.azure.azurelib.common.render.entity.AzEntityRendererPipeline;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * AzureLib renderer of a siege projectile with its own model {@code geo/entity/<name>.geo.json}, pointed along its
 * flight direction like a vanilla arrow instead of AzureLib's body yaw, without a shadow. A projectile without
 * animations has no animator, so drawing it animates nothing.
 *
 * @param <T> projectile entity class
 */
public class GeoProjectileRenderer<T extends SiegeProjectileEntity> extends AzEntityRenderer<T> {
    /**
     * Creates the renderer of a projectile without animations, drawn with AzureLib's default no-cull render type.
     *
     * @param context      renderer provider context supplied by vanilla
     * @param name         asset name of the projectile
     * @param shiftUp      how far the turned model is moved up from the entity position, in blocks
     * @param shiftForward how far the turned model is moved forward along the flight, in blocks
     */
    public GeoProjectileRenderer(EntityRendererProvider.Context context, String name, float shiftUp, float shiftForward) {
        this(context, name, shiftUp, shiftForward, null, false);
    }

    /**
     * Creates the renderer.
     *
     * @param context         renderer provider context supplied by vanilla
     * @param name            asset name of the projectile
     * @param shiftUp         how far the turned model is moved up from the entity position, in blocks
     * @param shiftForward    how far the turned model is moved forward along the flight, in blocks
     * @param animator        creates the animator of one projectile, or null for a model without animations
     * @param backFaceCulling whether to draw the model with the cutout render type with back-face culling, needed
     *                        when it has zero-thickness planes whose opposite faces lie in the same plane, which the
     *                        default no-cull render type draws both everywhere, so they z-fight and flicker
     */
    public GeoProjectileRenderer(EntityRendererProvider.Context context, String name, float shiftUp, float shiftForward,
                                 @Nullable Supplier<AzAnimator<UUID, T>> animator, boolean backFaceCulling) {
        super(config(name, shiftUp, shiftForward, animator, backFaceCulling), context);
    }

    /**
     * Builds the renderer configuration of a projectile.
     *
     * @param <T>             projectile entity class
     * @param name            asset name of the projectile
     * @param shiftUp         how far the turned model is moved up, in blocks
     * @param shiftForward    how far the turned model is moved forward, in blocks
     * @param animator        creates the animator of one projectile, or null
     * @param backFaceCulling whether to draw the model with back-face culling
     * @return the configuration
     */
    private static <T extends SiegeProjectileEntity> AzEntityRendererConfig<T> config(String name, float shiftUp, float shiftForward,
                                                                                   @Nullable Supplier<AzAnimator<UUID, T>> animator,
                                                                                   boolean backFaceCulling) {
        ResourceLocation texture = ObsidiaSiege.REGISTRAR.id("textures/entity/" + name + ".png");
        AzEntityRendererConfig.Builder<T> builder = AzEntityRendererConfig.<T>builder(ObsidiaSiege.REGISTRAR.id("geo/entity/" + name + ".geo.json"), texture)
                .setShadowRadius(0.0F)
                .setModelRenderer((pipeline, layers) -> new ModelRenderer<>((AzEntityRendererPipeline<T>) pipeline, layers, shiftUp, shiftForward));

        if (animator != null)
            builder.setAnimatorProvider(animator);

        if (backFaceCulling)
            builder.setRenderType(RenderType.entityCutout(texture));

        return builder.build();
    }

    /**
     * Model renderer that points the projectile's model along its flight.
     *
     * @param <T> projectile entity class
     */
    private static final class ModelRenderer<T extends SiegeProjectileEntity> extends AzEntityModelRenderer<T> {
        private final float shiftUp;
        private final float shiftForward;

        /**
         * Creates the model renderer.
         *
         * @param pipeline     render pipeline of the projectile renderer
         * @param layers       layer renderer of the pipeline
         * @param shiftUp      how far the turned model is moved up from the entity position, in blocks
         * @param shiftForward how far the turned model is moved forward along the flight, in blocks
         */
        private ModelRenderer(AzEntityRendererPipeline<T> pipeline, AzLayerRenderer<UUID, T> layers, float shiftUp, float shiftForward) {
            super(pipeline, layers);
            this.shiftUp = shiftUp;
            this.shiftForward = shiftForward;
        }

        /**
         * Points the model along the flight direction: like every model in the mod it faces -Z, so it is turned by
         * yaw + 180 onto the heading and pitched by the projectile's pitch (positive upwards), then moved by the shift
         * given to the constructor, so the part that should touch first lies on the entity position.
         *
         * @param projectile  projectile being rendered
         * @param poseStack   pose stack the rotation and shift are applied to
         * @param ageInTicks  entity age in ticks, unused
         * @param rotationYaw yaw computed by AzureLib, ignored
         * @param partialTick fraction of the current tick, used to interpolate the rotation
         * @param nativeScale model scale, unused
         */
        @Override
        protected void applyRotations(T projectile, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
            poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, projectile.yRotO, projectile.getYRot()) + 180.0F));
            poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, projectile.xRotO, projectile.getXRot())));
            poseStack.translate(0.0F, this.shiftUp, -this.shiftForward);
        }
    }
}
