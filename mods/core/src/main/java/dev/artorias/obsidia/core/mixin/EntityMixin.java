package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.core.model.ShapedEntities;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/**
 * Common mixin into every entity: its movement collides with the solid hitboxes of shaped entities and steps up onto
 * their slanted faces.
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

    /**
     * Adds the step heights of the slanted hitboxes of shaped entities to the ones vanilla found from the corners of
     * the collision shapes, see {@link ShapedEntities#withStepHeights}.
     *
     * @param box      the entity box before the step
     * @param shapes   collision shapes of the step
     * @param maxStep  highest step the entity takes
     * @param skip     height vanilla skips, the one the movement already reached
     * @param original vanilla search of step heights
     * @param movement the wanted movement
     * @return the step heights to try, sorted
     */
    @WrapOperation(method = "collide", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;collectCandidateStepUpHeights(Lnet/minecraft/world/phys/AABB;Ljava/util/List;FF)[F"))
    private float[] obsidia$addShapeStepHeights(AABB box, List<VoxelShape> shapes, float maxStep, float skip, Operation<float[]> original,
                                                @Local(argsOnly = true) Vec3 movement) {
        return ShapedEntities.withStepHeights(((Entity) (Object) this).level(), original.call(box, shapes, maxStep, skip), box, shapes,
                movement.x, movement.z, maxStep, skip);
    }
}
