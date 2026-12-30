package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Lockpicking;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets a led prisoner go when it or its captor leaves the game, on the server thread before vanilla saves the player,
 * ends the leaving player's lockpicking and finishes an execution it tries to leave ({@link Prisons#onLeave}).
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerListMixin() {
    }

    /**
     * Lets go before vanilla saves the leaving player with the player they ride or carry and removes the other one, and
     * forgets their lockpicking; an execution under way kills them first.
     *
     * @param player the player who logs out
     * @param info   callback of the injection, unused
     */
    @Inject(method = "remove(Lnet/minecraft/server/level/ServerPlayer;)V", at = @At("HEAD"))
    private void obsidia$letGoOnLeave(ServerPlayer player, CallbackInfo info) {
        Leading.onLeave(player);
        Lockpicking.onLeave(player);
        Prisons.onLeave(player);
    }
}
