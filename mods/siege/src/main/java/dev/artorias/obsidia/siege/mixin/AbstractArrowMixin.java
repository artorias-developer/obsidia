package dev.artorias.obsidia.siege.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Common mixin into arrows: lets the carrier of a player thrown by a catapult trace its move once a tick against
 * blocks with collision, blocks without collision and fluids together, instead of a second trace of its own next to
 * the vanilla one, which sees only block collision.
 */
@Mixin(AbstractArrow.class)
public abstract class AbstractArrowMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private AbstractArrowMixin() {
    }

    /**
     * Replaces the block trace of a flying arrow's move by {@link ThrownPassengerEntity#clipFlightPath} for the
     * thrown passenger's carrier; every other arrow keeps the vanilla trace.
     *
     * @param level    level the arrow flies in
     * @param context  the vanilla trace of the move
     * @param original the vanilla trace call
     * @return the first block or fluid the move touches, or a miss
     */
    @WrapOperation(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;clip(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;")
    )
    private BlockHitResult obsidia$clipThrownPassenger(Level level, ClipContext context, Operation<BlockHitResult> original) {
        if ((Object) this instanceof ThrownPassengerEntity carrier)
            return carrier.clipFlightPath(context.getFrom(), context.getTo());

        return original.call(level, context);
    }
}
