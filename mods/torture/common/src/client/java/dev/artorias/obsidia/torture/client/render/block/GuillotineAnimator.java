package dev.artorias.obsidia.torture.client.render.block;

import dev.artorias.obsidia.core.client.animation.AnimationControllers;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.entity.GuillotineBlockEntity;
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
 * AzureLib animator of one guillotine, with two controllers, since the animations of the board and of the blade never
 * share a bone. Every frame the board holds {@value #OPEN_ANIMATION} while the guillotine is open or
 * {@value #CLOSE_ANIMATION} while it closes, at the time since the client saw it open or close
 * ({@link GuillotineBlockEntity#getMovedTicks}); the blade holds {@value #RAISE_ANIMATION} while it rises and stays up,
 * or {@value #DROP_ANIMATION} while it falls, at the time since the client saw that start
 * ({@link GuillotineBlockEntity#getBladeMovedTicks}). A guillotine that comes into view later shows the ends of these
 * animations; a closed board and a fallen blade play nothing and stay in the rest pose.
 */
public class GuillotineAnimator extends AzBlockAnimator<GuillotineBlockEntity> {
    /**
     * Name of the animation that lifts the upper board.
     */
    public static final String OPEN_ANIMATION = "animation.guillotine.open";
    /**
     * Name of the animation that drops the upper board.
     */
    public static final String CLOSE_ANIMATION = "animation.guillotine.close";
    /**
     * Name of the animation that winds the blade up.
     */
    public static final String RAISE_ANIMATION = "animation.guillotine.raise";
    /**
     * Name of the animation that drops the blade.
     */
    public static final String DROP_ANIMATION = "animation.guillotine.drop";

    private static final String BOARD_CONTROLLER = "board";
    private static final String BLADE_CONTROLLER = "blade";
    private static final ResourceLocation ANIMATIONS = ObsidiaTorture.REGISTRAR.id("animations/entity/guillotine.animation.json");

    private final AzAnimationSequence openSequence = sequence(OPEN_ANIMATION);
    private final AzAnimationSequence closeSequence = sequence(CLOSE_ANIMATION);
    private final AzAnimationSequence raiseSequence = sequence(RAISE_ANIMATION);
    private final AzAnimationSequence dropSequence = sequence(DROP_ANIMATION);
    @Nullable
    private AzAnimationController<GuillotineBlockEntity> board;
    @Nullable
    private AzAnimationController<GuillotineBlockEntity> blade;
    @Nullable
    private AzAnimationSequence boardPlaying;
    @Nullable
    private AzAnimationSequence bladePlaying;

    /**
     * Creates the animator of one guillotine with the default AzureLib settings.
     */
    public GuillotineAnimator() {
        super(AzAnimatorConfig.defaultConfig());
        addUpdateHook(this::update);
    }

    /**
     * Returns a sequence of one animation held on its last frame.
     *
     * @param animation name of the animation
     * @return the sequence
     */
    private static AzAnimationSequence sequence(String animation) {
        return new AzAnimationSequenceBuilder()
                .queue(animation, stage -> stage.withPlayBehavior(AzPlayBehaviors.HOLD_ON_LAST_FRAME))
                .build();
    }

    /**
     * Adds the controllers of the board and the blade, without transitions.
     *
     * @param controllers container the controllers are added to
     */
    @Override
    public void registerControllers(AzAnimationControllerContainer<GuillotineBlockEntity> controllers) {
        this.board = AzAnimationController.builder(this, BOARD_CONTROLLER).setTransitionLength(0).build();
        this.blade = AzAnimationController.builder(this, BLADE_CONTROLLER).setTransitionLength(0).build();
        controllers.add(this.board);
        controllers.add(this.blade);
    }

    /**
     * Returns the animation file of the guillotine.
     *
     * @param guillotine unused
     * @return {@code animations/entity/guillotine.animation.json} of the mod
     */
    @Override
    public @NotNull ResourceLocation getAnimationLocation(GuillotineBlockEntity guillotine) {
        return ANIMATIONS;
    }

    /**
     * Before the controllers update, sets the board and the blade to their animations.
     *
     * @param guillotine  guillotine being animated
     * @param partialTick fraction of the current tick
     */
    private void update(GuillotineBlockEntity guillotine, float partialTick) {
        if (this.board == null || this.blade == null)
            return;

        float boardMoved = guillotine.getMovedTicks(partialTick);
        boolean boardAtRest = !guillotine.isOpen() && boardMoved >= GuillotineBlockEntity.CLOSE_TICKS;

        this.boardPlaying = play(this.board, this.boardPlaying, boardAtRest ? null : guillotine.isOpen() ? this.openSequence : this.closeSequence,
                boardMoved);

        float bladeMoved = guillotine.getBladeMovedTicks(partialTick);
        boolean down = guillotine.getBlade() == GuillotineBlade.DOWN;
        boolean bladeAtRest = down && bladeMoved >= GuillotineBlockEntity.DROP_TICKS;

        this.bladePlaying = play(this.blade, this.bladePlaying, bladeAtRest ? null : down ? this.dropSequence : this.raiseSequence, bladeMoved);
    }

    /**
     * Plays a sequence on a controller at a time, starting it if another one plays, or stops the controller.
     *
     * @param controller the controller
     * @param playing    the sequence it plays now, or {@code null}
     * @param wanted     the sequence it should play, or {@code null} for the rest pose
     * @param ticks      ticks since the movement started
     * @return the sequence it plays now
     */
    private static @Nullable AzAnimationSequence play(AzAnimationController<GuillotineBlockEntity> controller, @Nullable AzAnimationSequence playing,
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
