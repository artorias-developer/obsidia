package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.torture.capture.Prisons;
import java.util.List;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps an evoker held by a prison block that binds the hands ({@link Prisons#isHeld}) from casting the spell that
 * recolours sheep, the only one it casts without a target.
 */
@Mixin(targets = "net.minecraft.world.entity.monster.Evoker$EvokerWololoSpellGoal")
public abstract class EvokerWololoSpellGoalMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EvokerWololoSpellGoalMixin() {
    }

    /**
     * Lets a held evoker find no sheep, which also saves the search.
     *
     * @param level      level of the evoker
     * @param type       class of the sheep
     * @param conditions which sheep it looks for
     * @param evoker     the evoker
     * @param area       area it searches
     * @param original   vanilla's search
     * @return nothing for a held evoker, otherwise the sheep found
     */
    @WrapOperation(method = "canUse", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getNearbyEntities(Ljava/lang/Class;Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<?> obsidia$bindHands(Level level, Class<?> type, TargetingConditions conditions, LivingEntity evoker, AABB area, Operation<List<?>> original) {
        return Prisons.isHeld(evoker) ? List.of() : original.call(level, type, conditions, evoker, area);
    }
}
