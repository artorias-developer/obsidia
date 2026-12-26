package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.client.render.entity.SackLayer;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.CustomHeadLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps vanilla from drawing the icon of a worn sack on the head, where {@link SackLayer} draws its model.
 */
@Mixin(CustomHeadLayer.class)
public abstract class CustomHeadLayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private CustomHeadLayerMixin() {
    }

    /**
     * Leaves out the sack. Reached only for an item on the head that is no armor and no skull.
     *
     * @param renderer     renderer of the item
     * @param entity       the wearer
     * @param stack        item on the head
     * @param context      display context
     * @param leftHand     unused
     * @param poseStack    unused
     * @param bufferSource unused
     * @param light        unused
     * @return {@code false} for a sack
     */
    @WrapWithCondition(method = "render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;ILnet/minecraft/world/entity/LivingEntity;FFFFFF)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private boolean obsidia$leaveOutSack(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                         PoseStack poseStack, MultiBufferSource bufferSource, int light) {
        return !stack.is(ModItems.SACK);
    }
}
