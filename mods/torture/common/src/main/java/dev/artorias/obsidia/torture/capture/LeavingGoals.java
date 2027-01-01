package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.mixin.MobAccessor;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.jetbrains.annotations.Nullable;

/**
 * Gives mobs that leave a prison block their goal ({@link RunAwayGoal}, {@link WalkOutGoal}), one at a time.
 */
final class LeavingGoals {
    private static final int PRIORITY = -1;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private LeavingGoals() {
    }

    /**
     * Gives a mob a goal, before anything else it wants, in place of the one it got when it left a prison block before: a goal
     * that never started, since the mob was caught at once, does not take itself off.
     *
     * @param mob  the mob
     * @param goal the goal
     */
    static void give(Mob mob, Goal goal) {
        GoalSelector goals = ((MobAccessor) mob).obsidia$getGoalSelector();
        Goal old = find(goals);

        if (old != null)
            goals.removeGoal(old);

        goals.addGoal(PRIORITY, goal);
    }

    /**
     * Finds the goal a mob still has from leaving a prison block.
     *
     * @param goals the goals of the mob
     * @return the goal, or {@code null}
     */
    private static @Nullable Goal find(GoalSelector goals) {
        for (WrappedGoal wrapped : goals.getAvailableGoals()) {
            Goal goal = wrapped.getGoal();

            if (goal instanceof RunAwayGoal || goal instanceof WalkOutGoal)
                return goal;
        }

        return null;
    }
}
