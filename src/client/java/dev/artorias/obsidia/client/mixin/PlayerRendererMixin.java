package dev.artorias.obsidia.client.mixin;

import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
public abstract class PlayerRendererMixin {
	/**
	 * Lifts the model of a player operating a siege weapon so they stand on the ground. Only the drawn model moves,
	 * the player's position and first person camera stay unchanged.
	 */
	@Inject(method = "getRenderOffset(Lnet/minecraft/client/player/AbstractClientPlayer;F)Lnet/minecraft/world/phys/Vec3;", at = @At("RETURN"), cancellable = true)
	private void obsidia$standOnGround(AbstractClientPlayer player, float partialTick, CallbackInfoReturnable<Vec3> cir) {
		if (player.getVehicle() instanceof SiegeWeaponEntity weapon)
			cir.setReturnValue(cir.getReturnValue().add(0.0, weapon.getStandingGunnerRenderOffset(player), 0.0));
	}
}
