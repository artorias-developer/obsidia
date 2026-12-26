package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.UseItemGoal;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a mob whose hands are tied by a prison block or that hangs on a gallows ({@link Prisons#cannotSwallow}) from using items by itself: the
 * wandering trader from drinking its potion of invisibility and its milk.
 */
@Mixin(UseItemGoal.class)
public abstract class UseItemGoalMixin {
    /**
     * Shadow of the mob of the goal.
     */
    @Shadow
    @Final
    private Mob mob;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private UseItemGoalMixin() {
    }

    /**
     * Refuses to start or go on using the item. Only a goal vanilla would run costs the check.
     *
     * @param canUse vanilla's answer
     * @return {@code false} for such a mob, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = {"canUse", "canContinueToUse"}, at = @At("RETURN"))
    private boolean obsidia$bindHands(boolean canUse) {
        return canUse && !Prisons.cannotSwallow(this.mob);
    }
}
