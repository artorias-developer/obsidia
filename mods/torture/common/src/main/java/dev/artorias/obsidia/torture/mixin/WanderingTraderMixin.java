package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.world.entity.npc.WanderingTrader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a captive wandering trader ({@link Shackles#isCaptive}) from vanishing when its time is over, with the shackles
 * and the sack it wears. The time stands still meanwhile and goes on once it is free.
 */
@Mixin(WanderingTrader.class)
public abstract class WanderingTraderMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private WanderingTraderMixin() {
    }

    /**
     * Stops the countdown of a captive trader. Costs a look at the boots slot and the vehicle per tick of a trader.
     *
     * @param info callback of the injection, cancelled for a captive trader
     */
    @Inject(method = "maybeDespawn", at = @At("HEAD"), cancellable = true)
    private void obsidia$keepCaptive(CallbackInfo info) {
        if (Shackles.isCaptive((WanderingTrader) (Object) this))
            info.cancel();
    }
}
