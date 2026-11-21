package dev.artorias.obsidia.siege.client.render.entity.projectile;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.projectile.BallistaBolaEntity;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequenceBuilder;
import mod.azure.azurelib.common.animation.impl.AzEntityAnimator;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * AzureLib animator of one ballista bola: from its first tick on it plays {@link BallistaBolaEntity#FIRE_ANIMATION}
 * once and then loops {@link BallistaBolaEntity#SPIN_ANIMATION}. The bola drawn on a loaded ballista never ticks and
 * stays folded in the rest pose of the model.
 */
public class BallistaBolaAnimator extends AzEntityAnimator<BallistaBolaEntity> {
    private static final String CONTROLLER = "flight";
    private static final ResourceLocation ANIMATIONS = ObsidiaSiege.REGISTRAR.id("animations/entity/ballista_bola.animation.json");
    private static final AzAnimationSequence FLIGHT = new AzAnimationSequenceBuilder()
            .queue(BallistaBolaEntity.FIRE_ANIMATION, stage -> stage.withPlayBehavior(AzPlayBehaviors.PLAY_ONCE))
            .queue(BallistaBolaEntity.SPIN_ANIMATION, stage -> stage.withPlayBehavior(AzPlayBehaviors.LOOP))
            .build();

    @Nullable
    private AzAnimationController<BallistaBolaEntity> controller;
    private boolean started;

    /**
     * Creates the animator of one bola.
     */
    public BallistaBolaAnimator() {
        addUpdateHook(this::updateAnimation);
    }

    /**
     * Adds the controller of the flight animations, without transitions between them.
     *
     * @param controllers container the controller is added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<BallistaBolaEntity> controllers) {
        this.controller = AzAnimationController.builder(this, CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.controller);
    }

    /**
     * Returns the animation file of the bola.
     *
     * @param bola bola being animated, unused
     * @return {@code animations/entity/ballista_bola.animation.json} in the mod namespace
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(BallistaBolaEntity bola) {
        return ANIMATIONS;
    }

    /**
     * Starts the flight animations once the bola has ticked, so from its launch on.
     *
     * @param bola        bola being animated
     * @param partialTick fraction of the current tick, unused
     */
    private void updateAnimation(BallistaBolaEntity bola, float partialTick) {
        if (this.started || this.controller == null || bola.tickCount <= 0)
            return;

        this.started = true;
        AnimationControllers.start(this.controller, FLIGHT);
    }
}
