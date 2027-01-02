package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.client.siege.OutsideControls;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into {@code Minecraft} that disables attacking with the hand while the local player operates a siege
 * weapon, and lets a click that loads a weapon count once.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private MinecraftMixin() {
    }

    /**
     * Skips the attack click while operating a siege weapon: no arm swing, no hit on entities or blocks and no reset
     * of the attack cooldown, so the attack indicator does not appear under the crosshair.
     *
     * @param info callback used to cancel the attack, returning that no item use was blocked
     */
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void obsidia$noAttackAtSiegeWeapon(CallbackInfoReturnable<Boolean> info) {
        if (SiegeWeaponControls.getOperatedWeapon() != null)
            info.setReturnValue(false);
    }

    /**
     * Skips holding the attack key while operating a siege weapon, so blocks in reach are neither mined nor swung at.
     *
     * @param leftClick whether the attack key is held, unused
     * @param info      callback used to cancel the continued attack
     */
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void obsidia$noContinuedAttackAtSiegeWeapon(boolean leftClick, CallbackInfo info) {
        if (SiegeWeaponControls.getOperatedWeapon() != null)
            info.cancel();
    }

    /**
     * Skips the repeated uses of a key still held from a click that loaded or unloaded a siege weapon, see
     * {@link OutsideControls#skipsUse}.
     *
     * @param info callback used to cancel the use
     */
    @Inject(method = "startUseItem", at = @At("HEAD"), cancellable = true)
    private void obsidia$loadSiegeWeaponOnce(CallbackInfo info) {
        if (OutsideControls.skipsUse((Minecraft) (Object) this))
            info.cancel();
    }
}
