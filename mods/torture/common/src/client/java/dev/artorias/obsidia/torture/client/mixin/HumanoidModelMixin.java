package dev.artorias.obsidia.torture.client.mixin;

import dev.artorias.obsidia.torture.capture.Leading;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Stretches the right arm of a captor forward to the prisoner walking in front of them on the right. Every client poses
 * it from the synced passenger, so everyone sees the same.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    private static final float ARM_PITCH = -1.35F;
    private static final float ARM_OUTWARD = 0.3F;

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

        this.rightArm.xRot = ARM_PITCH;
        this.rightArm.yRot = ARM_OUTWARD;
        this.rightArm.zRot = 0.0F;
    }
}
