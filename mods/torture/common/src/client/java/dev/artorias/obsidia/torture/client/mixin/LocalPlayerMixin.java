package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.effect.ShackledEffect;
import dev.artorias.obsidia.torture.registry.ModMobEffects;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the hands of the own player busy while a prison block binds them ({@link Prisons#isHeld}, all but the cage), like vanilla
 * does while rowing a boat: no clicks, no swings, and the hands are lowered out of view. Also shows it the icon of worn
 * shackles.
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

    /**
     * Shows the icon of the shackles among the effects of the own player as long as it wears them ({@link ShackledEffect}),
     * told from the synced boots slot, so nothing is sent or saved. Costs a look at the boots slot and at the effects per
     * tick.
     *
     * @param info callback of the injection, unused
     */
    @Inject(method = "tick", at = @At("HEAD"))
    private void obsidia$showShackled(CallbackInfo info) {
        LocalPlayer self = (LocalPlayer) (Object) this;
        boolean shackled = Shackles.isShackled(self);

        if (shackled == self.hasEffect(ModMobEffects.SHACKLED))
            return;

        if (shackled)
            self.forceAddEffect(new MobEffectInstance(ModMobEffects.SHACKLED, MobEffectInstance.INFINITE_DURATION, 0, false, false, true), null);
        else
            self.removeEffect(ModMobEffects.SHACKLED);
    }
}
