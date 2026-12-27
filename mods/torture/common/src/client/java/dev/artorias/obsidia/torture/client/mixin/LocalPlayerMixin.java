package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the hands of the own player busy while a prison block binds them ({@link Prisons#isHeld}, all but the cage), like vanilla
 * does while rowing a boat: no clicks, no swings, and the hands are lowered out of view.
 */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LocalPlayerMixin() {
    }

    /**
     * Answers that the hands of a held player are busy.
     *
     * @param busy vanilla's answer
     * @return {@code true} for a held player, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "isHandsBusy", at = @At("RETURN"))
    private boolean obsidia$holdHands(boolean busy) {
        return busy || Prisons.isHeld((LocalPlayer) (Object) this);
    }
}
