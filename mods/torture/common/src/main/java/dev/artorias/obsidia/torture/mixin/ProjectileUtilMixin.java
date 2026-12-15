package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.torture.capture.Leading;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Lets a captor aim at the prisoner they lead. Vanilla's ray search skips every entity that rides with the searching
 * one (the same root vehicle), so the click that lets the prisoner go could never reach it.
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ProjectileUtilMixin() {
    }

    /**
     * Gives a prisoner led by the searching entity itself as its root vehicle, so it is found like any other entity;
     * every other candidate keeps vanilla's root vehicle. Costs a field read per candidate.
     *
     * @param candidate entity found along the ray
     * @param original  vanilla's call
     * @param searcher  entity whose ray it is
     * @return the candidate itself for a prisoner led by the searcher, otherwise its root vehicle
     */
    @WrapOperation(method = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getRootVehicle()Lnet/minecraft/world/entity/Entity;", ordinal = 0))
    private static Entity obsidia$findLedPrisoner(Entity candidate, Operation<Entity> original, @Local(argsOnly = true) Entity searcher) {
        if (candidate.getVehicle() == searcher && Leading.isLedBy(candidate, searcher))
            return candidate;

        return original.call(candidate);
    }
}
