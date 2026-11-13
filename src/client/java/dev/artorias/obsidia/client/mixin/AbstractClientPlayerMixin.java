package dev.artorias.obsidia.client.mixin;

import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
	/**
	 * Zooms the view while mounted on a siege weapon, the same amount as a fully drawn bow (FOV x0.85),
	 * respecting the "FOV Effects" accessibility slider.
	 */
	@Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
	private void obsidia$siegeWeaponZoom(CallbackInfoReturnable<Float> cir) {
		AbstractClientPlayer self = (AbstractClientPlayer)(Object)this;

		if (self.getVehicle() instanceof SiegeWeaponEntity) {
			float effectScale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();
			cir.setReturnValue(cir.getReturnValueF() * Mth.lerp(effectScale, 1.0F, 0.85F));
		}
	}
}
