package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import mod.azure.azurelib.common.animation.AzAnimatorConfig;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequenceBuilder;
import mod.azure.azurelib.common.animation.impl.AzBlockAnimator;
import mod.azure.azurelib.common.animation.play_behavior.AzPlayBehaviors;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * AzureLib animator of one cage: holds the {@value #OPEN_ANIMATION} animation every frame at the opening of the door
 * counted by the client ({@link CageBlockEntity#getDoorOpening}), so the door swings open and back over the same
 * animation, stands still while it does not move and is right on a client that sees it from the middle of a swing.
 * While the door is closed nothing plays and the door stays in its rest pose.
 */
public class CageAnimator extends AzBlockAnimator<CageBlockEntity> {
    /**
     * Name of the animation that swings the door open.
     */
    public static final String OPEN_ANIMATION = "animation.cage.open";

    private static final String CONTROLLER = "main";
    private static final ResourceLocation ANIMATIONS = ObsidiaTorture.REGISTRAR.id("animations/entity/cage.animation.json");

    private final AzAnimationSequence openSequence = new AzAnimationSequenceBuilder()
            .queue(OPEN_ANIMATION, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
            .build();
    @Nullable
    private AzAnimationController<CageBlockEntity> controller;

    /**
     * Creates the animator of one cage with the default AzureLib settings.
     */
    public CageAnimator() {
        super(AzAnimatorConfig.defaultConfig());
        addUpdateHook(this::updateDoor);
    }

    /**
     * Adds the single controller the door animation plays on, without transitions.
     *
     * @param controllers container the controller is added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<CageBlockEntity> controllers) {
        this.controller = AzAnimationController.builder(this, CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.controller);
    }

    /**
     * Returns the animation file of the cage.
     *
     * @param cage unused
     * @return {@code animations/entity/cage.animation.json} of the mod
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(CageBlockEntity cage) {
        return ANIMATIONS;
    }

    /**
     * Before the controller updates, stops the animation while the door is closed and otherwise starts it once and
     * sets it to the opening of the door.
     *
     * @param cage        cage being animated
     * @param partialTick fraction of the current tick
     */
    private void updateDoor(CageBlockEntity cage, float partialTick) {
        if (this.controller == null)
            return;

        float opening = cage.getDoorOpening(partialTick);

        if (opening <= 0.0F) {
            if (this.controller.currentAnimation() != null)
                AnimationControllers.stop(this.controller);

            return;
        }

        if (this.controller.currentAnimation() == null)
            AnimationControllers.start(this.controller, this.openSequence);

        if (this.controller.currentAnimation() == null)
            return;

        AnimationControllers.seek(this.controller, opening * this.controller.currentAnimation().animation().length());
    }
}
