package dev.artorias.obsidia.siege.client.render.entity.siege;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.SiegeWeaponAnimator;
import dev.artorias.obsidia.siege.entity.siege.CloudLadderEntity;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequenceBuilder;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;

/**
 * Animator of the cloud ladder: besides turning it and its wheels like every weapon, it holds the
 * {@value CloudLadderEntity#EXTEND_ANIMATION} animation every frame at the extension counted by the client
 * ({@link CloudLadderEntity#getExtension(float)}), so the upper part, the winch, the pulley and the rope stand where the
 * ladder is slid out, stand still while it does not change and are right on a client that sees it from the middle of a
 * change.
 */
public class CloudLadderAnimator extends SiegeWeaponAnimator<CloudLadderEntity> {
    private final AzAnimationSequence extendSequence = new AzAnimationSequenceBuilder()
            .queue(CloudLadderEntity.EXTEND_ANIMATION, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
            .build();

    /**
     * Creates the animator of one cloud ladder.
     *
     * @param wheelBones bones turned around X by the wheel angle
     */
    public CloudLadderAnimator(String... wheelBones) {
        super(CloudLadderEntity.PROPERTIES, wheelBones);
        addUpdateHook(this::updateExtension);
    }

    /**
     * Starts the extend animation once and sets it every frame, before the controller updates, to the extension.
     *
     * @param ladder      ladder being animated
     * @param partialTick fraction of the current tick
     */
    private void updateExtension(CloudLadderEntity ladder, float partialTick) {
        AzAnimationController<CloudLadderEntity> controller = getController();

        if (controller == null)
            return;

        if (controller.currentAnimation() == null)
            AnimationControllers.start(controller, this.extendSequence);

        if (controller.currentAnimation() == null)
            return;

        double length = controller.currentAnimation().animation().length();

        AnimationControllers.seek(controller, ladder.getExtension(partialTick) * length);
    }
}
