package dev.artorias.obsidia.torture.neoforge.mixin;

import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Frees a dead player of its shackles and the gallows, as {@link LivingEntityMixin} does for other entities: players have a
 * death of their own.
 */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerPlayerMixin() {
    }

    /**
     * Frees the player at the end of its death, after its drops have fallen.
     *
     * @param source cause of the death, unused
     * @param info   callback of the injection, unused
     */
    @Inject(method = "die", at = @At("TAIL"))
    private void obsidia$freeDead(DamageSource source, CallbackInfo info) {
        ServerPlayer self = (ServerPlayer) (Object) this;

        Gallows.onDeath(self);
        Shackles.onDeath(self);
    }
}
