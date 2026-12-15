package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.torture.capture.Leading;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws a led prisoner walking instead of sitting: vanilla gives every rider the sitting pose and still legs. Its body
 * keeps facing where the captor's body faces ({@code LivingEntityMixin}) and only the head turns, while vanilla turns the body
 * of a rider after its head.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityRendererMixin() {
    }

    /**
     * Keeps the model of a led prisoner out of the sitting pose.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0))
    private boolean obsidia$standLedPrisoner(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !isLed(entity);
    }

    /**
     * Draws the body of a led prisoner by its own rotation, skipping vanilla's turn of a rider's body after its head.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 1))
    private boolean obsidia$keepLedBody(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !isLed(entity);
    }

    /**
     * Keeps the drawn head of a led prisoner within the turn its body allows. Limited when drawn, not in the entity, so
     * every client shows the same head however long it has seen the prisoner.
     *
     * @param turn     angle from the body to the head, in degrees
     * @param original vanilla's call, the second one in the method
     * @param entity   the drawn entity
     * @return the limited angle for a led prisoner, otherwise vanilla's result
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;wrapDegrees(F)F", ordinal = 1))
    private float obsidia$limitLedHead(float turn, Operation<Float> original, @Local(argsOnly = true) LivingEntity entity) {
        float wrapped = original.call(turn);

        return isLed(entity) ? Leading.limitHeadTurn(wrapped) : wrapped;
    }

    /**
     * Lets the legs of a led prisoner follow its walk animation, which vanilla leaves out for riders.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 2))
    private boolean obsidia$walkLedPrisoner(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !isLed(entity);
    }

    /**
     * Tells whether a drawn entity is a led prisoner.
     *
     * @param entity the drawn entity
     * @return {@code true} if its vehicle leads it
     */
    private static boolean isLed(LivingEntity entity) {
        Entity vehicle = entity.getVehicle();

        return vehicle != null && Leading.isLedBy(entity, vehicle);
    }
}
