package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.IronMaidenBlockEntity;
import mod.azure.azurelib.common.animation.AzAnimatorConfig;
import mod.azure.azurelib.common.animation.controller.AzAnimationController;
import mod.azure.azurelib.common.animation.controller.AzAnimationControllerContainer;
import mod.azure.azurelib.common.animation.dispatch.command.sequence.AzAnimationSequence;
import mod.azure.azurelib.common.animation.impl.AzBlockAnimator;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * AzureLib animator of one iron maiden: every frame it holds the {@value #OPEN_ANIMATION} animation while the iron maiden is
 * open, or the {@value #CLOSE_ANIMATION} one while it closes, at the time since the client saw it open or close
 * ({@link IronMaidenBlockEntity#getMovedTicks}). An open iron maiden that comes into view later shows the end of the first one, a
 * closed one plays nothing and stays in its rest pose.
 */
public class IronMaidenAnimator extends AzBlockAnimator<IronMaidenBlockEntity> {
    /**
     * Name of the animation that swings the doors open.
     */
    public static final String OPEN_ANIMATION = "animation.iron_maiden.open";
    /**
     * Name of the animation that shuts the doors.
     */
    public static final String CLOSE_ANIMATION = "animation.iron_maiden.close";

    private static final String CONTROLLER = "main";
    private static final ResourceLocation ANIMATIONS = ObsidiaTorture.REGISTRAR.id("animations/entity/iron_maiden.animation.json");

    private final AzAnimationSequence openSequence = HeldAnimations.holdLastFrame(OPEN_ANIMATION);
    private final AzAnimationSequence closeSequence = HeldAnimations.holdLastFrame(CLOSE_ANIMATION);
    private final StrapsBone straps = new StrapsBone();
    @Nullable
    private AzAnimationController<IronMaidenBlockEntity> controller;
    @Nullable
    private AzAnimationSequence playing;

    /**
     * Creates the animator of one iron maiden with the default AzureLib settings.
     */
    public IronMaidenAnimator() {
        super(AzAnimatorConfig.defaultConfig());
        addUpdateHook(this::updateDoors);
    }

    /**
     * Adds the single controller the animations play on, without transitions.
     *
     * @param controllers container the controller is added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<IronMaidenBlockEntity> controllers) {
        this.controller = AzAnimationController.builder(this, CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.controller);
    }

    /**
     * Returns the animation file of the iron maiden.
     *
     * @param maiden unused
     * @return {@code animations/entity/iron_maiden.animation.json} of the mod
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(IronMaidenBlockEntity maiden) {
        return ANIMATIONS;
    }

    /**
     * Returns the straps of this iron maiden.
     *
     * @return the holder of their bone
     */
    StrapsBone getStraps() {
        return this.straps;
    }

    /**
     * Before the controller updates, starts the animation that belongs to the state of the iron maiden if another one
     * plays, and sets it to the time since the state changed.
     *
     * @param maiden      iron maiden being animated
     * @param partialTick fraction of the current tick
     */
    private void updateDoors(IronMaidenBlockEntity maiden, float partialTick) {
        if (this.controller == null)
            return;

        float moved = maiden.getMovedTicks(partialTick);
        boolean atRest = !maiden.isOpen() && moved >= IronMaidenBlockEntity.CLOSE_TICKS;

        this.playing = HeldAnimations.show(this.controller, this.playing, atRest ? null : maiden.isOpen() ? this.openSequence : this.closeSequence, moved);
    }
}
