package dev.artorias.obsidia.torture.client.mixin;

import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.client.render.item.WhipRenderer;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stretches the right arm of a captor forward to the prisoner walking in front of them on the right. Every client poses
 * it from the synced passenger, so everyone sees the same. Also strikes with the whip by its own animation.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Unique
    private static final float OBSIDIA$ARM_PITCH = -1.35F;
    @Unique
    private static final float OBSIDIA$ARM_OUTWARD = 0.3F;

    /**
     * Shadow of the right arm.
     */
    @Shadow
    @Final
    public ModelPart rightArm;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private HumanoidModelMixin() {
    }

    /**
     * Swings a whip with a windup over the shoulder instead of vanilla's attack animation, which strikes at once. Other
     * swings cost an item check, models that do not swing a comparison.
     *
     * @param entity     the posed entity
     * @param ageInTicks unused
     * @param info       callback of the injection
     */
    @Inject(method = "setupAttackAnimation(Lnet/minecraft/world/entity/LivingEntity;F)V", at = @At("HEAD"), cancellable = true)
    private void obsidia$swingWhip(LivingEntity entity, float ageInTicks, CallbackInfo info) {
        HumanoidModel<?> self = (HumanoidModel<?>) (Object) this;

        if (self.attackTime <= 0.0F || entity.swingingArm == null || !entity.getItemInHand(entity.swingingArm).is(ModItems.WHIP))
            return;

        HumanoidArm mainArm = entity.getMainArm();

        WhipRenderer.poseArms(self, entity.swingingArm == InteractionHand.MAIN_HAND ? mainArm : mainArm.getOpposite(), self.attackTime);
        info.cancel();
    }

    /**
     * Holds the right arm of a player who leads a prisoner forward and slightly outward, after vanilla posed it (also over
     * the swing of an attack); the player model copies it to its sleeve afterwards. The left arm stays vanilla's. Other
     * entities cost a type check.
     *
     * @param entity          the posed entity
     * @param limbSwing       unused
     * @param limbSwingAmount unused
     * @param ageInTicks      unused
     * @param netHeadYaw      unused
     * @param headPitch       unused
     * @param info            callback of the injection, unused
     */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void obsidia$holdPrisoner(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                                      float netHeadYaw, float headPitch, CallbackInfo info) {
        if (!(entity instanceof Player captor) || Leading.getPrisoner(captor) == null)
            return;

        this.rightArm.xRot = OBSIDIA$ARM_PITCH;
        this.rightArm.yRot = OBSIDIA$ARM_OUTWARD;
        this.rightArm.zRot = 0.0F;
    }
}
