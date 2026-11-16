package dev.artorias.obsidia.core.animation;

import java.util.function.ToDoubleFunction;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;

/**
 * Animation controller whose animation time can follow an external clock, e.g. the ticks of an action counted by the
 * client from synced state. While the clock gives a time, the animation shows exactly that moment: it stands still on
 * its frame while the clock is paused, continues from it afterwards, and starts from the middle on a client that sees
 * the action from its middle. GeckoLib's own clock only runs while the animatable is rendered and multiplies the whole
 * elapsed time by the speed modifier (a zero speed would jump back to the first frame), so it cannot do either;
 * without a time from the clock, and for triggered animations, the controller uses GeckoLib's clock as usual.
 *
 * @param <T> type of the animated object
 */
public class PausableAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
    private final ToDoubleFunction<T> clock;

    /**
     * Creates the controller.
     *
     * @param animatable         object animated by this controller
     * @param name               name of the controller
     * @param transitionTickTime ticks the controller takes to transition between animations
     * @param clock              ticks, before the speed modifier, the current animation has played at this frame, or a
     *                           negative value when GeckoLib's own clock applies
     * @param animationHandler   handler deciding which animations to play
     */
    public PausableAnimationController(T animatable, String name, int transitionTickTime, ToDoubleFunction<T> clock,
                                       AnimationStateHandler<T> animationHandler) {
        super(animatable, name, transitionTickTime, animationHandler);
        this.clock = clock;
    }

    /**
     * Sets the time offset so the elapsed time is the one of the clock. A call that restarts the time of a starting
     * animation still returns 0, which GeckoLib's transition into the new animation relies on; the following calls
     * return the clock's time adjusted by the speed modifier.
     *
     * @param tick current animation time
     * @return elapsed animation time adjusted by the speed modifier
     */
    @Override
    protected double adjustTick(double tick) {
        boolean reset = this.shouldResetTick;
        double adjusted = super.adjustTick(tick);
        double elapsed = isPlayingTriggeredAnimation() ? -1.0 : this.clock.applyAsDouble(this.animatable);

        if (elapsed < 0.0)
            return adjusted;

        this.tickOffset = tick - elapsed;

        return reset ? adjusted : super.adjustTick(tick);
    }
}
