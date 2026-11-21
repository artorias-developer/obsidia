package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.EntangledEntity;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin into players that lays a player thrown by a catapult face down for the whole flight and keeps them on it, and
 * stops an entangled player from jumping.
 */
@Mixin(Player.class)
public abstract class PlayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerMixin() {
    }

    /**
     * Gives a player riding a {@link ThrownPassengerEntity} the swimming pose, the vanilla pose of a player lying face
     * down, instead of the pose vanilla picks every tick. It runs on the server and on every client, and the pose is
     * synced data, so everyone sees the player lying; once the player gets off, vanilla picks the pose again.
     *
     * @param info callback used to skip the vanilla pose update
     */
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void obsidia$lieWhenThrown(CallbackInfo info) {
        Player self = (Player) (Object) this;

        if (self.getVehicle() instanceof ThrownPassengerEntity) {
            self.setPose(Pose.SWIMMING);
            info.cancel();
        }
    }

    /**
     * Keeps a player thrown by a catapult on the {@link ThrownPassengerEntity} until it lands: the sneak key does not
     * get them off. Vanilla checks it only on the server, so a client cannot get off on its own either.
     *
     * @param info callback whose return value is set to {@code false} while the player rides the carrier
     */
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void obsidia$stayWhenThrown(CallbackInfoReturnable<Boolean> info) {
        if (((Player) (Object) this).getVehicle() instanceof ThrownPassengerEntity)
            info.setReturnValue(false);
    }

    /**
     * Cancels the jump of an entangled player before the player override counts it (statistic, exhaustion). Runs on
     * every side, so the local player does not jump either.
     *
     * @param info callback info, cancelled for an entangled player
     */
    @Inject(method = "jumpFromGround", at = @At("HEAD"), cancellable = true)
    private void obsidia$noEntangledJump(CallbackInfo info) {
        if (((EntangledEntity) this).obsidia$isEntangled())
            info.cancel();
    }
}
