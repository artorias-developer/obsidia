package dev.artorias.obsidia.siege.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.ExplosiveProjectileEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * GeckoLib renderer of an explosive projectile (cannon ball, catapult boulder), centred on the entity position and
 * turned along its flight direction.
 *
 * @param <T> explosive projectile entity class
 */
public class ExplosiveProjectileRenderer<T extends ExplosiveProjectileEntity> extends GeoEntityRenderer<T> {
    private final float centerHeight;

    /**
     * GeckoLib renderer of an explosive projectile with the model {@code geo/entity/<name>.geo.json}.
     *
     * @param context            renderer provider context supplied by vanilla
     * @param name               asset name of the projectile
     * @param centerHeightPixels height of the projectile's centre in the model, in pixels
     */
    public ExplosiveProjectileRenderer(EntityRendererProvider.Context context, String name, float centerHeightPixels) {
        super(context, new DefaultedEntityGeoModel<>(ObsidiaSiege.REGISTRAR.id(name)));
        this.shadowRadius = 0.0F;
        this.centerHeight = centerHeightPixels / 16.0F;
    }

    /**
     * Turns the model along the flight direction like the ballista arrow (yaw + 180 for a -Z model, then the pitch),
     * so the projectile keeps the same face forward, and moves its centre onto the entity position, where it hits.
     * Its back ends up {@link ExplosiveProjectileEntity#getTailOffset()} behind the origin.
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
        poseStack.translate(0.0F, -this.centerHeight, 0.0F);
    }
}
