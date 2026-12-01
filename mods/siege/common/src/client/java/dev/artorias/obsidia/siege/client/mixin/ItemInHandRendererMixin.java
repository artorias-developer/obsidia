package dev.artorias.obsidia.siege.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the first person hand renderer that hides the hands while the player operates a siege weapon.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ItemInHandRendererMixin() {
    }

    /**
     * Hides both first person hands, with their items, while operating a siege weapon, so only the weapon is in view.
     *
     * @param partialTick fraction of the current tick, unused
     * @param poseStack   pose stack of the hands, unused
     * @param buffers     render buffers, unused
     * @param player      local player whose hands are drawn
     * @param light       packed light, unused
     * @param info        callback used to cancel drawing the hands
     */
    @Inject(
            method = "renderHandsWithItems(FLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;Lnet/minecraft/client/player/LocalPlayer;I)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void obsidia$hideHandsAtSiegeWeapon(float partialTick, PoseStack poseStack, MultiBufferSource.BufferSource buffers,
                                                LocalPlayer player, int light, CallbackInfo info) {
        if (player.getVehicle() instanceof SiegeWeaponEntity)
            info.cancel();
    }
}
