package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Guillotines;
import dev.artorias.obsidia.torture.capture.IronMaidens;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.client.render.entity.BurningStakePose;
import dev.artorias.obsidia.torture.client.render.entity.EscapePose;
import dev.artorias.obsidia.torture.client.render.entity.GallowsPose;
import dev.artorias.obsidia.torture.client.render.entity.GuillotinePose;
import dev.artorias.obsidia.torture.client.render.entity.HurtPose;
import dev.artorias.obsidia.torture.client.render.entity.IronMaidenPose;
import dev.artorias.obsidia.torture.client.render.entity.PilloryPose;
import dev.artorias.obsidia.torture.client.render.entity.PrisonerParts;
import dev.artorias.obsidia.torture.client.render.entity.SackLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws a led prisoner walking and a caged one standing instead of sitting: vanilla gives every rider the sitting pose
 * and still legs. Its body
 * keeps facing where the captor's body faces ({@code LivingEntityMixin}) and only the head turns, while vanilla turns the body
 * of a rider after its head. Also bends an entity held by a pillory into its boards ({@link PilloryPose}), lays one
 * held by a guillotine on its bench ({@link GuillotinePose}) and stands one held by a gallows straight, swinging on the
 * rope ({@link GallowsPose}), and ties one held by a burning stake to its post ({@link BurningStakePose}, writhing
 * while it burns), and stands one held by an iron maiden straight ({@link IronMaidenPose}). A hurt prisoner of any of the first four or of a cage flinches ({@link HurtPose}), at the stake not at the hits
 * of the fire. The head under a sack is left out ({@link SackLayer#hideHead}).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    /**
     * Shadow of the model shared by every entity of the renderer.
     */
    @Shadow
    protected EntityModel<?> model;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LivingEntityRendererMixin() {
    }

    /**
     * Keeps the model of a led or a caged prisoner out of the sitting pose.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led or a caged prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0))
    private boolean obsidia$standLedPrisoner(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !obsidia$isLed(entity) && !Cages.isCaged(entity);
    }

    /**
     * Draws the body of a led prisoner by its own rotation, skipping vanilla's turn of a rider's body after its head.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 1))
    private boolean obsidia$keepLedBody(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !obsidia$isLed(entity);
    }

    /**
     * Keeps the drawn head of a led prisoner within the turn its body allows. Limited when drawn, not in the entity, so
     * every client shows the same head however long it has seen the prisoner.
     *
     * @param turn     angle from the body to the head, in degrees
     * @param original vanilla's call, the second one in the method
     * @param entity   the drawn entity
     * @return the limited angle for a led prisoner, otherwise vanilla's result
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/util/Mth;wrapDegrees(F)F", ordinal = 1))
    private float obsidia$limitLedHead(float turn, Operation<Float> original, @Local(argsOnly = true) LivingEntity entity) {
        float wrapped = original.call(turn);

        return obsidia$isLed(entity) ? Leading.limitHeadTurn(wrapped) : wrapped;
    }

    /**
     * Lets the legs of a led prisoner follow its walk animation, which vanilla leaves out for riders.
     *
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return {@code false} for a led prisoner, otherwise whether it rides
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 2))
    private boolean obsidia$walkLedPrisoner(LivingEntity entity, Operation<Boolean> original) {
        return original.call(entity) && !obsidia$isLed(entity);
    }

    /**
     * Swings the body of an entity held by a gallows with the noose, before vanilla turns and scales it. Other entities
     * cost a field read and a type check.
     *
     * @param entity       the drawn entity
     * @param yaw          unused
     * @param partialTick  fraction of the current tick
     * @param poseStack    pose stack at the feet of the entity
     * @param bufferSource unused
     * @param light        unused
     * @param info         callback of the injection, unused
     */
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", ordinal = 0, shift = At.Shift.AFTER))
    private void obsidia$swingHanged(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light, CallbackInfo info) {
        if (Gallows.isHeld(entity))
            GallowsPose.swing(poseStack, entity, partialTick);
    }

    /**
     * Measures the scale the renderer gives the model of an entity held by a pillory, a guillotine or a gallows, so the pose fits
     * the holes of the boards. Other entities cost a field read and a type check.
     *
     * @param renderer    the renderer
     * @param entity      the drawn entity
     * @param poseStack   pose stack
     * @param partialTick fraction of the current tick
     * @param original    vanilla's call
     */
    @WrapOperation(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;scale(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;F)V"))
    private void obsidia$measureHeld(LivingEntityRenderer<?, ?> renderer, LivingEntity entity, PoseStack poseStack, float partialTick, Operation<Void> original) {
        if (!Prisons.isHeld(entity)) {
            original.call(renderer, entity, poseStack, partialTick);
            return;
        }

        float before = PrisonerParts.measure(poseStack);

        original.call(renderer, entity, poseStack, partialTick);
        PrisonerParts.setScale(PrisonerParts.measure(poseStack) / before * entity.getScale());
    }

    /**
     * Keeps an entity held by a guillotine from falling to its side while it dies: it already lies on the bench; one
     * held by a gallows keeps hanging and one in an iron maiden has no room to fall. Other entities cost a field read and a type check, only while they die or sleep.
     *
     * @param renderer the renderer
     * @param entity   the drawn entity
     * @param original vanilla's call
     * @return 0 for an entity held by a guillotine, a gallows or an iron maiden, otherwise vanilla's angle
     */
    @WrapOperation(method = "setupRotations", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/entity/LivingEntityRenderer;getFlipDegrees(Lnet/minecraft/world/entity/LivingEntity;)F"))
    private float obsidia$keepHeldLying(LivingEntityRenderer<?, ?> renderer, LivingEntity entity, Operation<Float> original) {
        return Guillotines.isHeld(entity) || Gallows.isHeld(entity) || IronMaidens.isHeld(entity) ? 0.0F : original.call(renderer, entity);
    }

    /**
     * Bends the model of an entity held by a pillory into the boards, lays the one held by a guillotine on its bench or
     * stands the one held by a gallows straight and notes its head for the noose or ties the one held by a burning stake
     * to its post, after vanilla and the model posed it;
     * then one getting out alone strains ({@link EscapePose}), a hurt one held by any of them or by a cage flinches, and the head under a sack is hidden. Other entities cost
     * two field reads, a type check and a look at the head slot.
     *
     * @param entity       the drawn entity
     * @param yaw          unused
     * @param partialTick  fraction of the current tick
     * @param poseStack    pose stack in model space
     * @param bufferSource unused
     * @param light        unused
     * @param info         callback of the injection, unused
     */
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER))
    private void obsidia$bendHeld(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light, CallbackInfo info) {
        if (Prisons.isHeld(entity)) {
            PilloryPose.apply(this.model, entity);
            GuillotinePose.apply(this.model, entity);
            GuillotinePose.layDown(poseStack, this.model, entity, partialTick);
            GallowsPose.apply(this.model, entity, partialTick);
            GallowsPose.measure(this.model, entity);
            BurningStakePose.apply(this.model, entity, partialTick);
            IronMaidenPose.apply(this.model, entity);
        }

        EscapePose.apply(this.model, entity, partialTick);
        EscapePose.turnToDoor(poseStack, entity, partialTick);
        HurtPose.apply(this.model, entity, partialTick);
        SackLayer.hideHead(this.model, entity);
    }

    /**
     * Gives the model its rest pose back after an entity held by a pillory, a guillotine, a gallows, a burning stake or
     * an iron maiden was drawn with it,
     * takes the flinch off a hurt caged one and shows the head hidden under a sack again.
     *
     * @param entity       the drawn entity
     * @param yaw          unused
     * @param partialTick  fraction of the current tick
     * @param poseStack    unused
     * @param bufferSource unused
     * @param light        unused
     * @param info         callback of the injection, unused
     */
    @Inject(method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V", at = @At("TAIL"))
    private void obsidia$restoreHeld(LivingEntity entity, float yaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light, CallbackInfo info) {
        PilloryPose.restore(this.model, entity);
        GuillotinePose.restore(this.model, entity);
        GallowsPose.restore(this.model, entity);
        BurningStakePose.restore(this.model, entity);
        IronMaidenPose.restore(this.model, entity);
        HurtPose.restore(this.model, entity, partialTick);
        EscapePose.restore(this.model, entity, partialTick);
        SackLayer.restoreHead(this.model, entity);
    }

    /**
     * Tells whether a drawn entity is a led prisoner.
     *
     * @param entity the drawn entity
     * @return {@code true} if its vehicle leads it
     */
    @Unique
    private static boolean obsidia$isLed(LivingEntity entity) {
        Entity vehicle = entity.getVehicle();

        return vehicle != null && Leading.isLedBy(entity, vehicle);
    }
}
