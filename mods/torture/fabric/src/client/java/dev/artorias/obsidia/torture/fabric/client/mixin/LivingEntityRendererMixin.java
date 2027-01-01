package dev.artorias.obsidia.torture.fabric.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Leading;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws a led prisoner walking and a caged one standing instead of sitting: riders get the sitting pose and still legs.
 * The body of a led prisoner keeps facing where the captor's body faces ({@code LivingEntityMixin}) and only the head turns, while
 * vanilla turns the body of a rider after its head.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityRendererMixin() {
    }

    /**
     * Keeps the model of a led or a caged prisoner out of the sitting pose.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led or a caged prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0))
    private boolean obsidia$standLedPrisoner(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !Leading.isLed(entity) && !Cages.isCaged(entity);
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
        return original.call(entity) && !Leading.isLed(entity);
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
        return original.call(entity) && !Leading.isLed(entity);
    }
}
