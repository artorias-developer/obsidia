package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.core.model.ShapedEntities;
import dev.artorias.obsidia.core.model.ShapedEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;
import java.util.function.Predicate;

/**
 * Common mixin into vanilla's entity ray search, used by projectiles and the player's aim: shaped entities are found
 * and hit by their hitboxes instead of their own box.
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ProjectileUtilMixin() {
    }

    /**
     * Near shaped entities, finds the candidates in one walk over the entity sections, the shaped ones by the
     * hitboxes that may touch the searched area instead of their own box, see {@link ShapedEntities#findRayCandidates};
     * elsewhere runs vanilla's lookup.
     *
     * @param level    level of the search
     * @param except   entity the search ignores
     * @param area     searched area
     * @param filter   condition every candidate has to meet
     * @param original vanilla entity lookup
     * @return the candidates of the search
     */
    @WrapOperation(method = {
            "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;"
    }, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private static List<Entity> obsidia$findShapedEntities(Level level, Entity except, AABB area, Predicate<? super Entity> filter,
                                                          Operation<List<Entity>> original) {
        List<Entity> found = ShapedEntities.findRayCandidates(level, except, area, filter);

        return found != null ? found : original.call(level, except, area, filter);
    }

    /**
     * Hands the pick box of a shaped entity to the ray tests instead of its own box, so the ray meets its hitboxes,
     * see {@link dev.artorias.obsidia.core.model.EntityShape#pickBox()}.
     *
     * @param candidate entity the ray is tested against
     * @param original  vanilla bounding box getter
     * @return the pick box of a shaped entity, otherwise its own box
     */
    @WrapOperation(method = {
            "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;",
            "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;"
    }, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private static AABB obsidia$usePickBox(Entity candidate, Operation<AABB> original) {
        if (candidate instanceof ShapedEntity shaped)
            return shaped.getShape().pickBox();

        return original.call(candidate);
    }
}
