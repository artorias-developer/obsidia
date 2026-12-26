package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.PiglinAi;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets a piglin held by a prison block that binds the hands ({@link Prisons#isHeld}) keep the gold it admires in its
 * hand: it throws nothing in return and puts nothing away until it is free.
 */
@Mixin(PiglinAi.class)
public abstract class PiglinAiMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PiglinAiMixin() {
    }

    /**
     * Skips putting away the item in the offhand. Runs only when a piglin would do it.
     *
     * @param piglin the piglin
     * @param barter whether it would throw items in return
     * @param info   callback of the injection, cancelled for a held piglin
     */
    @Inject(method = "stopHoldingOffHandItem", at = @At("HEAD"), cancellable = true)
    private static void obsidia$keepHolding(Piglin piglin, boolean barter, CallbackInfo info) {
        if (Prisons.isHeld(piglin))
            info.cancel();
    }
}
