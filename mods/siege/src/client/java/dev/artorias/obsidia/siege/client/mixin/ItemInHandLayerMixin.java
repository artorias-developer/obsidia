package dev.artorias.obsidia.siege.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the held item render layer that hides held items on the model of anyone operating a siege weapon.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ItemInHandLayerMixin() {
    }

    /**
     * Hides held items on the model of anyone operating a siege weapon (third person and for other players).
     *
     * @param poseStack       pose stack of the layer, unused
     * @param buffers         render buffers, unused
     * @param light           packed light, unused
     * @param entity          entity whose held items are drawn
     * @param limbSwing       limb swing animation value, unused
     * @param limbSwingAmount limb swing amount, unused
     * @param partialTick     fraction of the current tick, unused
     * @param ageInTicks      entity age in ticks, unused
     * @param netHeadYaw      head yaw relative to the body, unused
     * @param headPitch       head pitch, unused
     * @param info            callback used to cancel drawing the held items
     */
    @Inject(
            method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void obsidia$hideItemsAtSiegeWeapon(PoseStack poseStack, MultiBufferSource buffers, int light, LivingEntity entity,
                                                float limbSwing, float limbSwingAmount, float partialTick, float ageInTicks,
                                                float netHeadYaw, float headPitch, CallbackInfo info) {
        if (entity.getVehicle() instanceof SiegeWeaponEntity)
            info.cancel();
    }
}
