package dev.artorias.obsidia.torture.forge.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.fluids.FluidType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a shackled entity from rising in fluids, so it sinks unless it is led, and frees the dead of their shackles and the
 * gallows after their drops have fallen; the death event of Forge comes before them and may still be cancelled.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Skips the rise of a shackled entity in a fluid, players and mobs alike, so it sinks. A led prisoner rides its captor
     * and never gets here. Only an entity rising in a fluid costs the check.
     *
     * @param entity the entity rising
     * @param fluid  type of the fluid it rises in, unused
     * @return {@code false} for a shackled entity, otherwise {@code true}
     */
    @WrapWithCondition(method = "aiStep", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/LivingEntity;jumpInFluid(Lnet/minecraftforge/fluids/FluidType;)V", remap = false))
    private boolean obsidia$sinkShackled(LivingEntity entity, FluidType fluid) {
        return !Shackles.isShackled(entity);
    }

    /**
     * Frees a dead entity, on the server only, where vanilla tells the clients of its death.
     *
     * @param source cause of the death, unused
     * @param info   callback of the injection, unused
     */
    @Inject(method = "die", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;broadcastEntityEvent(Lnet/minecraft/world/entity/Entity;B)V"))
    private void obsidia$freeDead(DamageSource source, CallbackInfo info) {
        LivingEntity self = (LivingEntity) (Object) this;

        Gallows.onDeath(self);
        Shackles.onDeath(self);
    }
}
