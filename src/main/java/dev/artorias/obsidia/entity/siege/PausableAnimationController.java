package dev.artorias.obsidia.entity.siege;

import java.util.function.Predicate;

import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animation.AnimationController;

/**
 * Animation controller whose animation can be frozen on its current frame and later continued from it.
 * GeckoLib multiplies the whole elapsed animation time by the speed modifier, so a zero speed would jump back to the
 * first frame instead; this controller shifts its time offset by the time spent paused instead.
 *
 * @param <T> type of the animated object
 */
public class PausableAnimationController<T extends GeoAnimatable> extends AnimationController<T> {
	private final Predicate<T> pausePredicate;
	private double lastSeekTime = -1;

	/**
	 * Creates the controller.
	 *
	 * @param animatable         object animated by this controller
	 * @param name               name of the controller
	 * @param transitionTickTime ticks the controller takes to transition between animations
	 * @param pausePredicate     whether the animation is frozen at the moment
	 * @param animationHandler   handler deciding which animations to play
	 */
	public PausableAnimationController(T animatable, String name, int transitionTickTime, Predicate<T> pausePredicate,
			AnimationStateHandler<T> animationHandler) {
		super(animatable, name, transitionTickTime, animationHandler);
		this.pausePredicate = pausePredicate;
	}

	/**
	 * Moves the time offset forward by the time passed since the previous call while the animation is paused, so the
	 * elapsed animation time stays the same and the animation continues from that frame once it is no longer paused.
	 *
	 * @param tick current animation time
	 * @return elapsed animation time adjusted by the speed modifier
	 */
	@Override
	protected double adjustTick(double tick) {
		if (!this.shouldResetTick && this.lastSeekTime >= 0 && this.pausePredicate.test(this.animatable))
			this.tickOffset += tick - this.lastSeekTime;

		this.lastSeekTime = tick;

		return super.adjustTick(tick);
	}
}
