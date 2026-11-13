package dev.artorias.obsidia.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
	/**
	 * Hides held items on the model of anyone operating a siege weapon (third person and for other players).
	 */
	@Inject(
			method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void obsidia$hideItemsAtSiegeWeapon(PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity entity,
												 float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
												 float netHeadYaw, float headPitch, CallbackInfo ci) {
		if (entity.getVehicle() instanceof SiegeWeaponEntity)
			ci.cancel();
	}
}
