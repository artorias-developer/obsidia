package dev.artorias.obsidia.siege.client.render.entity.siege;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponProperties;
import mod.azure.azurelib.common.cache.object.GeoQuad;
import mod.azure.azurelib.common.cache.object.GeoVertex;
import mod.azure.azurelib.common.render.AzLayerRenderer;
import mod.azure.azurelib.common.render.AzRendererPipeline;
import mod.azure.azurelib.common.render.AzRendererPipelineContext;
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
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Vector3f;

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
     * @param backFaceCulling whether to draw the model with back-face culling, for every closed model without
     *                        see-through texels: the back faces are then left out already on the CPU, and coplanar
     *                        opposite faces of zero-thickness planes, which AzureLib's default no-cull render type
     *                        draws both everywhere so they z-fight, are each drawn only from their own side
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
                .setModelRenderer((pipeline, layers) -> new ModelRenderer<>((AzEntityRendererPipeline<T>) pipeline, layers,
                        backFaceCulling ? RenderType.entityCutout(texture) : null))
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
     * <p>
     * A model drawn with back-face culling leaves out the faces turned away from the camera already on the CPU, so
     * about half of its vertices are neither transformed, written nor uploaded; the GPU would discard exactly these
     * faces anyway, so the picture stays the same. This is done only in a pass seen from the pose stack origin with a
     * perspective projection (the world pass: vanilla keeps the camera rotation in the model-view matrix and gives
     * entities a pose stack holding only their offset from the camera); any other pass (a shader shadow pass, a GUI)
     * draws every face as before.
     *
     * @param <T> siege weapon entity class
     */
    private static final class ModelRenderer<T extends SiegeWeaponEntity> extends AzEntityModelRenderer<T> {
        private static final float CAMERA_SHIFT_MARGIN = 0.25F;

        @Nullable
        private final RenderType culledType;
        private final Vector3f first = new Vector3f();
        private final Vector3f second = new Vector3f();
        private final Vector3f third = new Vector3f();
        private boolean cullBackFaces;

        /**
         * Creates the model renderer.
         *
         * @param pipeline   render pipeline of the weapon renderer
         * @param layers     layer renderer of the pipeline
         * @param culledType render type with back-face culling the model is drawn with, or null for a model drawn
         *                   without culling, whose faces are all written
         */
        private ModelRenderer(AzEntityRendererPipeline<T> pipeline, AzLayerRenderer<UUID, T> layers, @Nullable RenderType culledType) {
            super(pipeline, layers);
            this.culledType = culledType;
        }

        /**
         * Renders the model, leaving out its back faces when this pass culls them, see the class description. A pass
         * drawn with another render type (the breaking cracks, an invisible or glowing weapon) writes every face.
         *
         * @param context    render context of the weapon, its pose stack holding the weapon's place in the pass
         * @param isReRender whether a layer draws the model again
         */
        @Override
        public void render(AzRendererPipelineContext<UUID, T> context, boolean isReRender) {
            this.cullBackFaces = this.culledType != null && context.renderType() == this.culledType
                    && isSeenFromOrigin(context.poseStack().last().pose());
            super.render(context, isReRender);
        }

        /**
         * Tells whether a pass looks from the pose stack origin: the pose holds only a translation (vanilla's world
         * pass) and the projection is a perspective one.
         *
         * @param pose pose of the entity before its own transforms
         * @return whether the camera sits at the origin of the pose stack
         */
        private static boolean isSeenFromOrigin(Matrix4f pose) {
            if ((pose.properties() & Matrix4fc.PROPERTY_TRANSLATION) == 0)
                return false;

            Matrix4f projection = RenderSystem.getProjectionMatrix();

            return projection.m03() != 0.0F || projection.m13() != 0.0F || projection.m23() != 0.0F;
        }

        /**
         * Writes a quad unless it is turned away from the camera in a pass that culls back faces.
         *
         * @param context   render context of the weapon
         * @param quad      quad of a cube
         * @param poseState pose of the cube
         * @param normal    normal of the quad in the pose
         */
        @Override
        protected void createVerticesOfQuad(AzRendererPipelineContext<UUID, T> context, GeoQuad quad, Matrix4f poseState, Vector3f normal) {
            if (this.cullBackFaces && facesAway(quad, poseState))
                return;

            super.createVerticesOfQuad(context, quad, poseState, normal);
        }

        /**
         * Tells whether a quad is turned away from the camera at the origin, like the GPU decides it: by the winding of
         * its first three placed corners, not by its stored normal, which AzureLib flips for flat cubes. The quad must
         * face away by more than {@value #CAMERA_SHIFT_MARGIN} blocks: view bobbing moves the real eye a little off
         * the origin, and a face seen almost edge-on from there must still be written.
         *
         * @param quad      quad of a cube
         * @param poseState pose of the cube
         * @return whether the GPU would discard the quad as a back face from anywhere near the origin
         */
        private boolean facesAway(GeoQuad quad, Matrix4f poseState) {
            GeoVertex[] vertices = quad.vertices();
            Vector3f a = poseState.transformPosition(vertices[0].position(), this.first);
            Vector3f b = poseState.transformPosition(vertices[1].position(), this.second).sub(a);
            Vector3f c = poseState.transformPosition(vertices[2].position(), this.third).sub(a);
            Vector3f normalOfWinding = b.cross(c);
            float distance = normalOfWinding.dot(a);

            return distance > 0.0F && distance * distance > CAMERA_SHIFT_MARGIN * CAMERA_SHIFT_MARGIN * normalOfWinding.lengthSquared();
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
