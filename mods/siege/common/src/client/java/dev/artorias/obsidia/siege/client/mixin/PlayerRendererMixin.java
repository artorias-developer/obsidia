package dev.artorias.obsidia.siege.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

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
     * @param offset render offset vanilla and other mods computed
     * @param player player being rendered
     * @return the offset lifted for a player standing at a siege weapon, otherwise unchanged
     */
    @ModifyReturnValue(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"))
    private Vec3 obsidia$standOnGround(Vec3 offset, @Local(argsOnly = true) AbstractClientPlayer player) {
        if (player.getVehicle() instanceof SiegeWeaponEntity weapon && weapon.getSeat(player) != SiegeWeaponEntity.SEAT_AMMO)
            return offset.add(0.0, weapon.getStandingGunnerRenderOffset(player), 0.0);

        return offset;
    }
}
