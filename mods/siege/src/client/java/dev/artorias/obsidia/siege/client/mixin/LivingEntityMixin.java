package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into living entities that makes gunners of siege weapons walk along with a rolling weapon.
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
     * still none.
     *
     * @param flying whether vertical movement counts, unused: the gunner walks on the ground
     * @param ci     callback used to skip the vanilla measurement
     */
    @Inject(method = "calculateEntityAnimation(Z)V", at = @At("HEAD"), cancellable = true)
    private void obsidia$walkWithSiegeWeapon(boolean flying, CallbackInfo ci) {
        if (((LivingEntity) (Object) this).getVehicle() instanceof SiegeWeaponEntity weapon) {
            updateWalkAnimation((float) Mth.length(weapon.getX() - weapon.xo, weapon.getZ() - weapon.zo));
            ci.cancel();
        }
    }
}
