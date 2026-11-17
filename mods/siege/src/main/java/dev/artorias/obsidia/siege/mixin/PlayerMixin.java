package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Mixin into players that lays a player thrown by a catapult face down for the whole flight and keeps them on it.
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
     * @param ci callback used to skip the vanilla pose update
     */
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void obsidia$lieWhenThrown(CallbackInfo ci) {
        Player self = (Player) (Object) this;

        if (self.getVehicle() instanceof ThrownPassengerEntity) {
            self.setPose(Pose.SWIMMING);
            ci.cancel();
        }
    }

    /**
     * Keeps a player thrown by a catapult on the {@link ThrownPassengerEntity} until it lands: the sneak key does not
     * get them off. Vanilla checks it only on the server, so a client cannot get off on its own either.
     *
     * @param cir callback whose return value is set to {@code false} while the player rides the carrier
     */
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void obsidia$stayWhenThrown(CallbackInfoReturnable<Boolean> cir) {
        if (((Player) (Object) this).getVehicle() instanceof ThrownPassengerEntity)
            cir.setReturnValue(false);
    }
}
