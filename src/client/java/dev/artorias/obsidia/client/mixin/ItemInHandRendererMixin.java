package dev.artorias.obsidia.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
	/**
	 * Hides both first person hands, with their items, while operating a siege weapon, so only the weapon is in view.
	 */
	@Inject(
			method = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/player/LocalPlayer;I)V",
			at = @At("HEAD"),
			cancellable = true
	)
	private void obsidia$hideHandsAtSiegeWeapon(float partialTick, PoseStack poseStack, MultiBufferSource.BufferSource buffers,
												LocalPlayer player, int light, CallbackInfo ci) {
		if (player.getVehicle() instanceof SiegeWeaponEntity)
			ci.cancel();
	}
}
