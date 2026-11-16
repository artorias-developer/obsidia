package dev.artorias.obsidia.siege.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * GeckoLib renderer of the ballista arrow projectile, pointed along its flight direction like a vanilla arrow.
 */
public class BallistaArrowRenderer extends GeoEntityRenderer<BallistaArrowEntity> {
    /**
     * Height of the shaft in the model, in blocks.
     */
    public static final float SHAFT_HEIGHT = 2.0F / 16.0F;
    /**
     * Z coordinate of the tip in the model, in blocks.
     */
    public static final float TIP_Z = -16.5F / 16.0F;
    /**
     * How far the tip is in front of the entity position, in blocks.
     */
    public static final float TIP_LEAD = 2.0F / 16.0F;

    /**
     * GeckoLib renderer of the ballista arrow, model {@code geo/entity/ballista_arrow.geo.json}.
     *
     * @param context renderer provider context supplied by vanilla
     */
    public BallistaArrowRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ObsidiaSiege.REGISTRAR.id("ballista_arrow")));
        this.shadowRadius = 0.0F;
    }

    /**
     * Uses back-face culling like the vanilla arrow. The model is made of zero-thickness planes whose up and down
     * faces lie in the same plane; GeckoLib's default no-cull render type draws both of them everywhere, so they
     * z-fight and flicker. With culling each face is only drawn from its own side.
     *
     * @param arrow        arrow being rendered, unused
     * @param texture      texture of the arrow model
     * @param bufferSource render buffers, unused
     * @param partialTick  fraction of the current tick, unused
     * @return the cutout render type with back-face culling
     */
    @Override
    public RenderType getRenderType(BallistaArrowEntity arrow, ResourceLocation texture, @Nullable MultiBufferSource bufferSource, float partialTick) {
        return RenderType.entityCutout(texture);
    }

    /**
     * Points the model along the flight direction instead of GeckoLib's living-entity body yaw. Like every model in
     * the mod the arrow faces -Z, so it is turned by yaw + 180 onto the heading, and pitched up by the arrow's pitch
     * (positive upwards). The model is then shifted so its shaft runs through the entity position and its tip leads it
     * by {@link #TIP_LEAD}, like the vanilla arrow, so it sticks into blocks and mobs by the tip.
     * The tail ends up {@link dev.artorias.obsidia.siege.entity.projectile.BallistaArrowEntity#TAIL_OFFSET} blocks behind
     * the origin.
     *
     * @param arrow       arrow being rendered
     * @param poseStack   pose stack the rotation and shift are applied to
     * @param ageInTicks  entity age in ticks, unused
     * @param rotationYaw body yaw computed by GeckoLib, ignored
     * @param partialTick fraction of the current tick, used to interpolate the rotation
     * @param nativeScale model scale, unused
     */
    @Override
    protected void applyRotations(BallistaArrowEntity arrow, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, arrow.yRotO, arrow.getYRot()) + 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, arrow.xRotO, arrow.getXRot())));
        poseStack.translate(0.0F, -SHAFT_HEIGHT, -(TIP_Z + TIP_LEAD));
    }
}
