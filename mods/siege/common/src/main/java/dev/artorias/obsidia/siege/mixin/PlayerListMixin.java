package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Common mixin into the server's player list: a player thrown by a catapult who logs out in the air lands before
 * being saved, see {@link ThrownPassengerEntity#landOnLogout()}, and a player riding a siege weapon gets off it first,
 * so they are saved where they get off and not at the riding position, which lies partly in the ground beside or
 * under the weapon. A loader's disconnect event is not used because it may run on the network thread; this runs on
 * the server thread.
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerListMixin() {
    }

    /**
     * Lands the leaving player's catapult flight, or takes the leaving player off the siege weapon they ride and puts
     * them where a passenger gets off ({@link SiegeWeaponEntity#getDismountLocationForPassenger}), before vanilla saves
     * the player and removes them.
     *
     * @param player the player who logs out
     * @param info   callback of the injection, unused
     */
    @Inject(method = "remove(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("HEAD"))
    private void obsidia$landThrownPlayer(ServerPlayer player, CallbackInfo info) {
        if (player.getVehicle() instanceof ThrownPassengerEntity carrier)
            carrier.landOnLogout();
        else if (player.getVehicle() instanceof SiegeWeaponEntity)
            player.stopRiding();
    }
}
