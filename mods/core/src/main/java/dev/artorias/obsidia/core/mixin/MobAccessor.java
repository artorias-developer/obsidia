package dev.artorias.obsidia.core.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.GoalSelector;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Common accessor of a mob's goal and target selectors, so a mod can give a vanilla mob extra goals.
 */
@Mixin(Mob.class)
public interface MobAccessor {
    /**
     * Returns the selector of the mob's goals.
     *
     * @return the goal selector
     */
    @Accessor("goalSelector")
    GoalSelector obsidia$getGoalSelector();

    /**
     * Returns the selector of the mob's target goals.
     *
     * @return the target selector
     */
    @Accessor("targetSelector")
    GoalSelector obsidia$getTargetSelector();
}
