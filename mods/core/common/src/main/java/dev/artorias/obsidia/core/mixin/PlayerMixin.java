package dev.artorias.obsidia.core.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.core.api.LockedPassengers;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps a player on a vehicle they are locked on ({@link LockedPassengers}): the sneak key does not dismount them.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerMixin() {
    }

    /**
     * Answers that a locked passenger never wants to get off; vanilla asks it every tick the player rides, only then,
     * and the check costs a field read when nothing is locked.
     *
     * @param wants vanilla's answer, whether the sneak key is held
     * @return {@code false} for a locked passenger, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "wantsToStopRiding", at = @At("RETURN"))
    private boolean obsidia$keepLockedPassenger(boolean wants) {
        return wants && !LockedPassengers.isLocked((Player) (Object) this);
    }
}
