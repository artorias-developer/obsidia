package dev.artorias.obsidia.siege.fabric.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws gunners of siege weapons standing instead of sitting, with the walking animation, and a player thrown by a catapult
 * with straight legs; the passenger of an ammo seat sits like any rider.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityRendererMixin() {
    }

    /**
     * Gunners of siege weapons are drawn standing, the passenger of the ammo seat sitting, a player riding a
     * {@link ThrownPassengerEntity} lying with straight legs (the lying itself is the swimming pose). In 1.21.1 the sitting pose comes from
     * {@code model.riding = entity.isPassenger()} (the first {@code isPassenger} call in {@code render}).
     * Only the drawn pose changes, the position and camera stay the same; {@code PlayerRendererMixin} lifts the model
     * onto the ground. Wrapped rather than redirected, so other mods changing the same call still apply.
     *
     * @param entity   the entity being rendered
     * @param original the wrapped {@code isPassenger} call, with other mods' changes
     * @return whether the entity is drawn sitting: it rides something that is neither a siege weapon nor a thrown
     *         passenger carrier, or sits in the ammo seat of a siege weapon
     */
    @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0)
    )
    private boolean obsidia$standAtSiegeWeapon(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !obsidia$standsAtSiegeWeapon(entity) && !(entity.getVehicle() instanceof ThrownPassengerEntity);
    }

    /**
     * Lets the legs of siege weapon gunners play the walking animation, which vanilla skips for every passenger
     * (the third {@code isPassenger} call in {@code render}); the second one, which limits the head turn on living
     * mounts, is left alone. The animation is driven by the weapon's movement, see {@code LivingEntityMixin}.
     *
     * @param entity   the entity being rendered
     * @param original the wrapped {@code isPassenger} call, with other mods' changes
     * @return whether the walking animation is skipped: the entity rides something that is not a siege weapon, or
     *         sits in the ammo seat of a siege weapon
     */
    @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 2)
    )
    private boolean obsidia$walkAtSiegeWeapon(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !obsidia$standsAtSiegeWeapon(entity);
    }

    /**
     * Checks whether an entity stands at a siege weapon: it rides one and is not in its ammo seat.
     *
     * @param entity the entity being rendered
     * @return whether the entity is drawn standing at a siege weapon
     */
    @Unique
    private static boolean obsidia$standsAtSiegeWeapon(LivingEntity entity) {
        return entity.getVehicle() instanceof SiegeWeaponEntity weapon && weapon.getSeat(entity) != SiegeWeaponEntity.SEAT_AMMO;
    }
}
