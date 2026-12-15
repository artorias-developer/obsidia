package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.core.client.render.EntityLegs;
import dev.artorias.obsidia.siege.entity.EntangledEntity;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the living entity renderer that draws gunners of siege weapons standing instead of sitting,
 * with the walking animation; the passenger of an ammo seat sits like any rider and cannot turn its head all the way round, a player thrown by a catapult lies
 * with straight legs; the legs of an entangled entity only shuffle, bound by the ropes of a bola.
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Model of the renderer.
     */
    @Shadow
    protected EntityModel<?> model;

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
     * Keeps the drawn head of the passenger of an ammo seat within {@link SiegeWeaponEntity#MAX_HEAD_TURN} of its body,
     * which the weapon holds. Limited when drawn, so it also covers mobs and looks the same for every player.
     *
     * @param turn     angle from the body to the head, in degrees
     * @param original the wrapped {@code wrapDegrees} call, the second one in {@code render}, with other mods' changes
     * @param entity   the entity being rendered
     * @return the limited angle for the passenger of an ammo seat, otherwise the original result
     */
    @WrapOperation(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;wrapDegrees(F)F", ordinal = 1)
    )
    private float obsidia$limitPassengerHead(float turn, Operation<Float> original, @Local(argsOnly = true) LivingEntity entity) {
        float wrapped = original.call(turn);

        return entity.getVehicle() instanceof SiegeWeaponEntity weapon && weapon.getSeat(entity) == SiegeWeaponEntity.SEAT_AMMO
                ? Mth.clamp(wrapped, -SiegeWeaponEntity.MAX_HEAD_TURN, SiegeWeaponEntity.MAX_HEAD_TURN) : wrapped;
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

    /**
     * Cuts the step of an entangled entity right after vanilla posed the model, unless it rides something: the legs
     * found by {@link EntityLegs} keep only a small share of their swing ({@link EntityLegs#restrain}), so they move a
     * little, as slowly as the entity walks, and stay inside the ropes. Layers drawn after it (armor, the ropes) follow.
     *
     * @param entity       the entity being rendered
     * @param yaw          yaw of the entity, unused
     * @param partialTick  fraction of the current tick, unused
     * @param poseStack    pose stack, unused
     * @param bufferSource render buffers, unused
     * @param light        packed light, unused
     * @param info         callback info, unused
     */
    @Inject(
            method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER)
    )
    private void obsidia$bindLegs(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light,
                                  CallbackInfo info) {
        if (!this.model.riding && ((EntangledEntity) entity).obsidia$isEntangled())
            EntityLegs.restrain(EntityLegs.of(this.model));
    }
}
