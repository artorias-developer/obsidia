package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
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
 * AzureLib animator of one gallows. Every frame the stool holds {@value #KICK_ANIMATION} at the time since it was kicked
 * away while it lies, or {@value #SET_ANIMATION} at the time since it was set up again, from the synced times
 * ({@link GallowsBlockEntity#getStoolTicks}); a stool standing still plays nothing and stays in the rest pose. So a
 * gallows coming into view shows the stool where it is at that moment.
 */
public class GallowsAnimator extends AzBlockAnimator<GallowsBlockEntity> {
    /**
     * Name of the animation that kicks the stool away.
     */
    public static final String KICK_ANIMATION = "animation.gallows.kick";
    /**
     * Name of the animation that sets the stool up again.
     */
    public static final String SET_ANIMATION = "animation.gallows.set";

    private static final String STOOL_CONTROLLER = "stool";
    private static final ResourceLocation ANIMATIONS = ObsidiaTorture.REGISTRAR.id("animations/entity/gallows.animation.json");

    private final AzAnimationSequence kickSequence = new AzAnimationSequenceBuilder()
            .queue(KICK_ANIMATION, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
            .build();
    private final AzAnimationSequence setSequence = new AzAnimationSequenceBuilder()
            .queue(SET_ANIMATION, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
            .build();
    @Nullable
    private AzAnimationController<GallowsBlockEntity> stool;
    @Nullable
    private AzAnimationSequence playing;

    /**
     * Creates the animator of one gallows with the default AzureLib settings.
     */
    public GallowsAnimator() {
        super(AzAnimatorConfig.defaultConfig());
        addUpdateHook(this::update);
    }

    /**
     * Adds the controller of the stool, without transitions.
     *
     * @param controllers container the controller is added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<GallowsBlockEntity> controllers) {
        this.stool = AzAnimationController.builder(this, STOOL_CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.stool);
    }

    /**
     * Returns the animation file of the gallows.
     *
     * @param gallows unused
     * @return {@code animations/entity/gallows.animation.json} of the mod
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(GallowsBlockEntity gallows) {
        return ANIMATIONS;
    }

    /**
     * Before the controller updates, sets the stool to where it is: the kick while it lies, the setting up while it
     * is set up, nothing once it stands still.
     *
     * @param gallows     gallows being animated
     * @param partialTick fraction of the current tick
     */
    private void update(GallowsBlockEntity gallows, float partialTick) {
        if (this.stool == null)
            return;

        float ticks = gallows.getStoolTicks(partialTick);
        boolean kicked = gallows.isKicked();

        if (!kicked && (ticks == PrisonBlockEntity.NEVER_MOVED || ticks >= GallowsBlockEntity.SET_TICKS)) {
            if (this.stool.currentAnimation() != null)
                AnimationControllers.stop(this.stool);

            this.playing = null;
            return;
        }

        AzAnimationSequence wanted = kicked ? this.kickSequence : this.setSequence;

        if (this.playing != wanted || this.stool.currentAnimation() == null)
            AnimationControllers.start(this.stool, wanted);

        this.playing = wanted;

        if (this.stool.currentAnimation() != null)
            AnimationControllers.seek(this.stool, Math.min(ticks, this.stool.currentAnimation().animation().length()));
    }
}
