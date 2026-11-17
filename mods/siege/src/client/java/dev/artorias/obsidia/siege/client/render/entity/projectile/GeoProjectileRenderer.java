package dev.artorias.obsidia.siege.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.SiegeProjectileEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * GeckoLib renderer of a siege projectile with its own model, pointed along its flight direction like a vanilla arrow
 * instead of GeckoLib's living-entity body yaw, without a shadow.
 *
 * @param <T> projectile entity class
 */
public class GeoProjectileRenderer<T extends SiegeProjectileEntity & GeoEntity> extends GeoEntityRenderer<T> {
    private final float shiftUp;
    private final float shiftForward;

    /**
     * Creates the renderer with the model {@code geo/entity/<name>.geo.json}.
     *
     * @param context      renderer provider context supplied by vanilla
     * @param name         asset name of the projectile
     * @param shiftUp      how far the turned model is moved up from the entity position, in blocks
     * @param shiftForward how far the turned model is moved forward along the flight, in blocks
     */
    public GeoProjectileRenderer(EntityRendererProvider.Context context, String name, float shiftUp, float shiftForward) {
        super(context, new DefaultedEntityGeoModel<>(ObsidiaSiege.REGISTRAR.id(name)));
        this.shadowRadius = 0.0F;
        this.shiftUp = shiftUp;
        this.shiftForward = shiftForward;
    }

    /**
     * Points the model along the flight direction: like every model in the mod it faces -Z, so it is turned by yaw + 180
     * onto the heading and pitched by the projectile's pitch (positive upwards), then moved by the shift given to the
     * constructor, so the part that should touch first lies on the entity position.
     *
     * @param projectile  projectile being rendered
     * @param poseStack   pose stack the rotation and shift are applied to
     * @param ageInTicks  entity age in ticks, unused
     * @param rotationYaw body yaw computed by GeckoLib, ignored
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
