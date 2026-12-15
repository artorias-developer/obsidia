package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.torture.capture.Shackles;
import java.util.function.Predicate;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the crosshair of a shackled player off entities, so they can neither hit nor use them; this version has no
 * attribute for the reach. The server refuses such clicks anyway ({@link Shackles}).
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GameRendererMixin() {
    }

    /**
     * Finds no entity under the crosshair of a shackled player; blocks are found as usual.
     *
     * @param viewer   the camera entity
     * @param start    start of the view ray
     * @param end      end of the view ray
     * @param area     searched area
     * @param filter   which entities count
     * @param distance squared length of the ray
     * @param original vanilla's search
     * @return {@code null} for a shackled player, otherwise vanilla's result
     */
    @WrapOperation(method = "pick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private @Nullable EntityHitResult obsidia$reachNoEntity(Entity viewer, Vec3 start, Vec3 end, AABB area, Predicate<Entity> filter, double distance,
                                                            Operation<EntityHitResult> original) {
        return viewer instanceof Player player && Shackles.isShackled(player) ? null
                : original.call(viewer, start, end, area, filter, distance);
    }
}
