package dev.artorias.obsidia.torture.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CapeLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Leaves out the cape of an entity held by a pillory, a guillotine or a gallows: vanilla draws it on an upright back, where
 * the bent or lying body is not, and over the rope and the knot of a hanged one.
 */
@Mixin(CapeLayer.class)
public abstract class CapeLayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private CapeLayerMixin() {
    }

    /**
     * Skips the cape of a held entity. Others cost a field read and a type check.
     *
     * @param poseStack       unused
     * @param bufferSource    unused
     * @param light           unused
     * @param entity          the drawn entity
     * @param limbSwing       unused
     * @param limbSwingAmount unused
     * @param partialTick     unused
     * @param ageInTicks      unused
     * @param netHeadYaw      unused
     * @param headPitch       unused
     * @param info            callback of the injection, cancelled for a held entity
     */
    @Inject(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/client/player/AbstractClientPlayer;FFFFFF)V",
            at = @At("HEAD"), cancellable = true)
    private void obsidia$skipHeld(PoseStack poseStack, MultiBufferSource bufferSource, int light, AbstractClientPlayer entity, float limbSwing, float limbSwingAmount,
                                  float partialTick, float ageInTicks, float netHeadYaw, float headPitch, CallbackInfo info) {
        if (Prisons.isHeld(entity))
            info.cancel();
    }
}
