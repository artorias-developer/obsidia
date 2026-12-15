package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a shackled mob from attacking: vanilla's targeting (goals, brains, revenge) asks whether the mob can attack
 * an entity before picking it and while keeping it, so a shackled mob picks no target and drops the one it has, melee
 * and ranged alike. Shackled players are held by the shackles' own rules.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Answers that a shackled mob can attack nothing. Only an attack vanilla would allow costs the check.
     *
     * @param canAttack vanilla's answer
     * @return {@code false} for a shackled mob, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "canAttack(Lnet/minecraft/world/entity/LivingEntity;)Z", at = @At("RETURN"))
    private boolean obsidia$disarmShackled(boolean canAttack) {
        return canAttack && !Shackles.isDisarmed((LivingEntity) (Object) this);
    }

    /**
     * Cancels the jump of a shackled entity; players are stopped earlier by {@code PlayerMixin}, whose override also counts
     * the jump.
     *
     * @param info callback info, cancelled for a shackled entity
     */
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void obsidia$noShackledJump(CallbackInfo info) {
        if (Shackles.isShackled((LivingEntity) (Object) this))
            info.cancel();
    }
}
