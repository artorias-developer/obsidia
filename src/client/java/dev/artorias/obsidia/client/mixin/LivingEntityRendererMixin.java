package dev.artorias.obsidia.client.mixin;

import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	/**
	 * Gunners of siege weapons are drawn standing. In 1.21.1 the sitting pose comes from
	 * {@code model.riding = entity.isPassenger()} (the first {@code isPassenger} call in {@code render}); only that
	 * call is changed, so the legs still do not play the walking animation while riding.
	 * Only the drawn pose changes, the position and camera stay the same; {@code PlayerRendererMixin} lifts the model
	 * onto the ground.
	 */
	@Redirect(
			method = "render(Lnet/minecraft/world/entity/LivingEntity;FFLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isPassenger()Z", ordinal = 0)
	)
	private boolean obsidia$standAtSiegeWeapon(LivingEntity entity) {
		return entity.isPassenger() && !(entity.getVehicle() instanceof SiegeWeaponEntity);
	}
}
