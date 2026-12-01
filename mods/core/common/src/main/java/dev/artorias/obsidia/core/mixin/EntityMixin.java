package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.core.model.ShapedEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Common mixin into every entity: its movement collides with the solid hitboxes of shaped entities. Vanilla stepping of
 * this version lifts the entity by its whole step height and lowers it after the horizontal move, so it steps onto the
 * slanted faces of the hitboxes without any extra hook.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityMixin() {
    }

    /**
     * Adds the solid hitboxes of the shaped entities around the movement to the entity collisions vanilla found, see
     * {@link ShapedEntities#withCollisions}.
     *
     * @param level    level of the moving entity
     * @param mover    the moving entity
     * @param area     area of the movement
     * @param original vanilla search of entity collisions
     * @return the collision shapes vanilla found, with the hitboxes added
     */
    @WrapOperation(method = "collide", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"))
    private List<VoxelShape> obsidia$addShapeCollisions(Level level, Entity mover, AABB area, Operation<List<VoxelShape>> original) {
        return ShapedEntities.withCollisions(level, mover, area, original.call(level, mover, area));
    }
}
