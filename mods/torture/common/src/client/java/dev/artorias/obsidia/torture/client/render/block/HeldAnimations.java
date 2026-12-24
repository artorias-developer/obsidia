package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequenceBuilder;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;
import org.jetbrains.annotations.Nullable;

/**
 * What the animators of the prisons share: animations that hold their last frame and are shown at a synced time
 * instead of running on their own, so every client shows the same moment.
 */
final class HeldAnimations {
    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private HeldAnimations() {
    }

    /**
     * Builds a sequence of one animation that holds its last frame.
     *
     * @param animation name of the animation
     * @return the sequence
     */
    static AzAnimationSequence holdLastFrame(String animation) {
        return new AzAnimationSequenceBuilder()
                .queue(animation, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
                .build();
    }

    /**
     * Shows a sequence on a controller at a time, starting it if another one plays, or stops the controller.
     *
     * @param controller the controller
     * @param playing    the sequence it plays now, or {@code null}
     * @param wanted     the sequence it should play, or {@code null} for the rest pose
     * @param ticks      ticks since the movement started
     * @return the sequence it plays now
     */
    static @Nullable AzAnimationSequence show(AzAnimationController<?> controller, @Nullable AzAnimationSequence playing,
                                              @Nullable AzAnimationSequence wanted, float ticks) {
        if (wanted == null) {
            if (controller.currentAnimation() != null)
                AnimationControllers.stop(controller);

            return null;
        }

        if (playing != wanted || controller.currentAnimation() == null)
            AnimationControllers.start(controller, wanted);

        if (controller.currentAnimation() != null)
            AnimationControllers.seek(controller, Math.min(ticks, controller.currentAnimation().animation().length()));

        return wanted;
    }
}
