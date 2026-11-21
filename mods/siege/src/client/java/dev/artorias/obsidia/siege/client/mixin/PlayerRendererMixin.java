package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into the player renderer that lifts gunners of siege weapons so their standing model is on the ground.
 */
@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private PlayerRendererMixin() {
    }

    /**
     * Lifts the model of a player standing at a siege weapon so they stand on the ground. Only the drawn model moves,
     * the player's position and first person camera stay unchanged. The passenger of the ammo seat sits where they are.
     *
     * @param player      player being rendered
     * @param partialTick fraction of the current tick, unused
     * @param info        callback holding the vanilla render offset, replaced with the lifted one
     */
    @Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
    private void obsidia$standOnGround(AbstractClientPlayer player, float partialTick, CallbackInfoReturnable<Vec3> info) {
        if (player.getVehicle() instanceof SiegeWeaponEntity weapon && weapon.getSeat(player) != SiegeWeaponEntity.SEAT_AMMO)
            info.setReturnValue(info.getReturnValue().add(0.0, weapon.getStandingGunnerRenderOffset(player), 0.0));
    }
}
