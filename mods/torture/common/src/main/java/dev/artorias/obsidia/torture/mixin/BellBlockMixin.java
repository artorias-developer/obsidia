package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps a villager held by a prison block that binds the hands ({@link Prisons#isHeld}) from ringing a bell in reach.
 */
@Mixin(BellBlock.class)
public abstract class BellBlockMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private BellBlockMixin() {
    }

    /**
     * Leaves the bell still for a held entity. Costs the check once per ringing.
     *
     * @param ringer    who rings the bell, or {@code null}
     * @param level     level of the bell, unused
     * @param pos       position of the bell, unused
     * @param direction side it is hit from, unused
     * @param info      callback of the injection, set to not rung for a held entity
     */
    @Inject(method = "attemptToRing(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;)Z", at = @At("HEAD"), cancellable = true)
    private void obsidia$bindHands(@Nullable Entity ringer, Level level, BlockPos pos, @Nullable Direction direction, CallbackInfoReturnable<Boolean> info) {
        if (ringer != null && Prisons.isHeld(ringer))
            info.setReturnValue(false);
    }
}
