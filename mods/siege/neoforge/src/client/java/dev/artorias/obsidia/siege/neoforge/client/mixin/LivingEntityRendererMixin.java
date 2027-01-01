package dev.artorias.obsidia.siege.neoforge.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws gunners of siege weapons standing instead of sitting, with the walking animation, and a player thrown by a catapult
 * with straight legs; the passenger of an ammo seat sits like any rider.
 * NeoForge asks once whether the entity sits and uses the answer for the pose and the legs, where vanilla asks each time.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityRendererMixin() {
    }

    /**
     * Gunners of siege weapons are drawn standing and their legs play the walking animation, which is left out for entities that sit.
     * The animation is driven by the movement of the weapon, see {@code LivingEntityMixin}.
     *
     * @param entity   the drawn entity
     * @param original the wrapped call, with the changes of other mods
     * @return whether the entity sits: it rides something and does not stand at a siege weapon
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0))
    private boolean obsidia$standAtSiegeWeapon(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !obsidia$standsAtSiegeWeapon(entity);
    }

    /**
     * A player riding a {@link ThrownPassengerEntity} lies with straight legs (the lying itself is the swimming pose), still
     * without the walking animation.
     *
     * @param model    the model of the renderer
     * @param riding   whether the model would be drawn sitting
     * @param original the wrapped write, with the changes of other mods
     * @param entity   the drawn entity
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/model/EntityModel;riding:Z", opcode = Opcodes.PUTFIELD))
    private void obsidia$straightenThrown(EntityModel<?> model, boolean riding, Operation<Void> original, @Local(argsOnly = true) LivingEntity entity) {
        original.call(model, riding && !(entity.getVehicle() instanceof ThrownPassengerEntity));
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
