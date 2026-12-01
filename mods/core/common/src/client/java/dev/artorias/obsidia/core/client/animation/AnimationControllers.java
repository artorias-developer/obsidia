package dev.artorias.obsidia.core.client.animation;

import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.dispatch.AzDispatchSide;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;

/**
 * Helpers for AzureLib animation controllers driven by the client from synced state, instead of by animation commands
 * sent from the server. An animation can follow an external clock ({@link #seek}): it then shows exactly the moment
 * the clock gives, stands still while the clock is paused and starts from the middle on a client that sees the action
 * from its middle. The clock is the caller's, e.g. the ticks of an action counted by the client.
 */
public final class AnimationControllers {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private AnimationControllers() {
    }

    /**
     * Starts a sequence from its first frame on this very frame, also when the controller already plays or holds the
     * same sequence. AzureLib would otherwise ignore a sequence it already plays, and spend the frame after a started
     * sequence in its transition state, showing the first frame there even with no transition time, so an animation
     * seeked right after starting would flash its first frame once.
     *
     * @param controller controller to play the sequence on
     * @param sequence   sequence to play; a sequence with no stages stops the controller
     */
    public static void start(AzAnimationController<?> controller, AzAnimationSequence sequence) {
        stop(controller);
        controller.run(AzDispatchSide.CLIENT, sequence);

        if (controller.stateMachine().isTransitioning())
            controller.stateMachine().play();
    }

    /**
     * Moves the playing animation to a moment, from where it keeps playing at its speed until the next seek. Called
     * every frame before the controllers update, it makes the animation follow the caller's clock.
     *
     * @param controller controller playing the animation
     * @param tick       moment of the animation, in ticks
     */
    public static void seek(AzAnimationController<?> controller, double tick) {
        controller.controllerTimer().seek(tick);
    }

    /**
     * Stops whatever the controller plays; AzureLib eases the bones back to their rest pose.
     *
     * @param controller controller to stop
     */
    public static void stop(AzAnimationController<?> controller) {
        controller.stateMachine().stop();
        controller.setCurrentAnimation(null);
    }
}
