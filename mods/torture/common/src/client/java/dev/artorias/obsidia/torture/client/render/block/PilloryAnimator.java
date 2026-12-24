package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.PilloryBlockEntity;
import mod.azure.azurelib.common.animation.AzAnimatorConfig;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.impl.AzBlockAnimator;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * AzureLib animator of one pillory: every frame it holds the {@value #OPEN_ANIMATION} animation while the pillory is
 * open, or the {@value #CLOSE_ANIMATION} one while it closes, at the time since the client saw it open or close
 * ({@link PilloryBlockEntity#getMovedTicks}). An open pillory that comes into view later shows the end of the first one, a
 * closed one plays nothing and stays in its rest pose.
 */
public class PilloryAnimator extends AzBlockAnimator<PilloryBlockEntity> {
    /**
     * Name of the animation that lifts the upper board.
     */
    public static final String OPEN_ANIMATION = "animation.pillory.open";
    /**
     * Name of the animation that drops the upper board.
     */
    public static final String CLOSE_ANIMATION = "animation.pillory.close";

    private static final String CONTROLLER = "main";
    private static final ResourceLocation ANIMATIONS = ObsidiaTorture.REGISTRAR.id("animations/entity/pillory.animation.json");

    private final AzAnimationSequence openSequence = HeldAnimations.holdLastFrame(OPEN_ANIMATION);
    private final AzAnimationSequence closeSequence = HeldAnimations.holdLastFrame(CLOSE_ANIMATION);
    @Nullable
    private AzAnimationController<PilloryBlockEntity> controller;
    @Nullable
    private AzAnimationSequence playing;

    /**
     * Creates the animator of one pillory with the default AzureLib settings.
     */
    public PilloryAnimator() {
        super(AzAnimatorConfig.defaultConfig());
        addUpdateHook(this::updateBoard);
    }

    /**
     * Adds the single controller the animations play on, without transitions.
     *
     * @param controllers container the controller is added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<PilloryBlockEntity> controllers) {
        this.controller = AzAnimationController.builder(this, CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.controller);
    }

    /**
     * Returns the animation file of the pillory.
     *
     * @param pillory unused
     * @return {@code animations/entity/pillory.animation.json} of the mod
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(PilloryBlockEntity pillory) {
        return ANIMATIONS;
    }

    /**
     * Before the controller updates, starts the animation that belongs to the state of the pillory if another one
     * plays, and sets it to the time since the state changed.
     *
     * @param pillory     pillory being animated
     * @param partialTick fraction of the current tick
     */
    private void updateBoard(PilloryBlockEntity pillory, float partialTick) {
        if (this.controller == null)
            return;

        float moved = pillory.getMovedTicks(partialTick);
        boolean atRest = !pillory.isOpen() && moved >= PilloryBlockEntity.CLOSE_TICKS;

        this.playing = HeldAnimations.show(this.controller, this.playing, atRest ? null : pillory.isOpen() ? this.openSequence : this.closeSequence, moved);
    }
}
