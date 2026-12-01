package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into living entities that makes gunners of siege weapons walk along with a rolling weapon and players
 * thrown by a catapult lie down at once.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityMixin() {
    }

    /**
     * Vanilla walking animation step: advances the leg swing by a distance moved this tick.
     *
     * @param distance distance moved this tick, in blocks
     */
    @Shadow
    protected abstract void updateWalkAnimation(float distance);

    /**
     * Drives the walking animation of a gunner by the distance the siege weapon moved this tick. Vanilla measures the
     * entity's own movement, which is zero for a passenger at this point because the weapon moves its gunner only
     * after the gunner's tick, so the legs would stand still. Weapons are ticked before their passengers, so the
     * weapon's movement of the current tick is known; a slowly rolling cannon gives a slow walk, a weapon standing
     * still none. The passenger of the ammo seat sits and keeps the vanilla measurement.
     *
     * @param flying whether vertical movement counts, unused: the gunner walks on the ground
     * @param info   callback used to skip the vanilla measurement
     */
    @Inject(method = "calculateEntityAnimation(Z)V", at = @At("HEAD"), cancellable = true)
    private void obsidia$walkWithSiegeWeapon(boolean flying, CallbackInfo info) {
        LivingEntity self = (LivingEntity) (Object) this;

        if (self.getVehicle() instanceof SiegeWeaponEntity weapon && weapon.getSeat(self) != SiegeWeaponEntity.SEAT_AMMO) {
            updateWalkAnimation((float) Mth.length(weapon.getX() - weapon.xo, weapon.getZ() - weapon.zo));
            info.cancel();
        }
    }

    /**
     * Draws a player riding a {@link ThrownPassengerEntity} fully lying from the first frame of the flight. The pose is
     * already the swimming one (see {@code PlayerMixin}), but vanilla eases into it over about half a second.
     *
     * @param partialTick fraction of the current tick, unused
     * @param info        callback holding the vanilla swim amount, replaced with 1 while thrown
     */
    @Inject(method = "getSwimAmount(F)F", at = @At("HEAD"), cancellable = true)
    private void obsidia$lieAtOnceWhenThrown(float partialTick, CallbackInfoReturnable<Float> info) {
        if (((LivingEntity) (Object) this).getVehicle() instanceof ThrownPassengerEntity)
            info.setReturnValue(1.0F);
    }
}
