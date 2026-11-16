package dev.artorias.obsidia.siege.client.render.entity.projectile;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.CannonBallEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

/**
 * GeckoLib renderer of the cannon ball, centred on the entity position and turned along its flight direction.
 */
public class CannonBallRenderer extends GeoEntityRenderer<CannonBallEntity> {
    /**
     * Height of the ball's centre in the model, in blocks.
     */
    public static final float CENTER_HEIGHT = 2.0F / 16.0F;

    /**
     * GeckoLib renderer of the cannon ball, model {@code geo/entity/cannon_ball.geo.json}.
     *
     * @param context renderer provider context supplied by vanilla
     */
    public CannonBallRenderer(EntityRendererProvider.Context context) {
        super(context, new DefaultedEntityGeoModel<>(ObsidiaSiege.REGISTRAR.id("cannon_ball")));
        this.shadowRadius = 0.0F;
    }

    /**
     * Turns the model along the flight direction like the ballista arrow (yaw + 180 for a -Z model, then the pitch),
     * so the ball keeps the same face forward, and moves its centre onto the entity position, where the ball hits.
     * The back of the ball ends up {@link CannonBallEntity#TAIL_OFFSET} behind the origin.
     *
     * @param ball        ball being rendered
     * @param poseStack   pose stack the rotation and shift are applied to
     * @param ageInTicks  entity age in ticks, unused
     * @param rotationYaw body yaw computed by GeckoLib, ignored
     * @param partialTick fraction of the current tick, used to interpolate the rotation
     * @param nativeScale model scale, unused
     */
    @Override
    protected void applyRotations(CannonBallEntity ball, PoseStack poseStack, float ageInTicks, float rotationYaw, float partialTick, float nativeScale) {
        poseStack.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partialTick, ball.yRotO, ball.getYRot()) + 180.0F));
        poseStack.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, ball.xRotO, ball.getXRot())));
        poseStack.translate(0.0F, -CENTER_HEIGHT, 0.0F);
    }
}
