package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.client.render.item.WhipRenderer;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Draws the whip in the hand of an entity model with its own model. Only here the drawn arm is known, whose turn is
 * undone for the lash.
 */
@Mixin(ItemInHandLayer.class)
public abstract class ItemInHandLayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ItemInHandLayerMixin() {
    }

    /**
     * Draws a held whip instead of vanilla's flat item. Any other item costs one comparison.
     *
     * @param renderer     renderer of held items
     * @param entity       entity holding the item
     * @param stack        the item
     * @param context      place the item is drawn in
     * @param leftHand     whether it is the left hand
     * @param poseStack    pose stack in the space of the held item
     * @param bufferSource render buffers
     * @param light        packed light
     * @param original     vanilla's call
     * @param arm          arm holding the item
     */
    @WrapOperation(method = "renderArmWithItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void obsidia$renderWhip(ItemInHandRenderer renderer, LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand,
                                    PoseStack poseStack, MultiBufferSource bufferSource, int light, Operation<Void> original,
                                    @Local(argsOnly = true) HumanoidArm arm) {
        if (stack.is(ModItems.WHIP)) {
            ModelPart armPart = null;

            if (((RenderLayer<?, ?>) (Object) this).getParentModel() instanceof HumanoidModel<?> model)
                armPart = arm == HumanoidArm.LEFT ? model.leftArm : model.rightArm;

            if (WhipRenderer.renderThirdPerson(entity, stack, arm, armPart, poseStack, bufferSource, light))
                return;
        }

        original.call(renderer, entity, stack, context, leftHand, poseStack, bufferSource, light);
    }
}
