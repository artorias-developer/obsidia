package dev.artorias.obsidia.torture.neoforge.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Leading;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws a led prisoner walking and a caged one standing instead of sitting: riders get the sitting pose and still legs.
 * The body of a led prisoner keeps facing where the captor's body faces ({@code LivingEntityMixin}) and only the head turns, while
 * vanilla turns the body of a rider after its head.
 * NeoForge asks once whether the entity sits and uses the answer for the pose, the body and the legs, where vanilla asks each time.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityRendererMixin() {
    }

    /**
     * A led prisoner is drawn standing, by the rotation of its own body, and its legs follow its walk animation.
     *
     * @param entity   the drawn entity
     * @param original the wrapped call, with the changes of other mods
     * @return {@code false} for a led prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0))
    private boolean obsidia$walkLedPrisoner(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !Leading.isLed(entity);
    }

    /**
     * A caged prisoner stands with still legs.
     *
     * @param model    the model of the renderer
     * @param riding   whether the model would be drawn sitting
     * @param original the wrapped write, with the changes of other mods
     * @param entity   the drawn entity
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/model/EntityModel;riding:Z", opcode = Opcodes.PUTFIELD))
    private void obsidia$standCaged(EntityModel<?> model, boolean riding, Operation<Void> original, @Local(argsOnly = true) LivingEntity entity) {
        original.call(model, riding && !Cages.isCaged(entity));
    }
}
