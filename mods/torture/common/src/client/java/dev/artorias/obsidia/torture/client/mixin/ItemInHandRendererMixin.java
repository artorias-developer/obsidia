package dev.artorias.obsidia.torture.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.client.render.item.WhipRenderer;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the whip in the own hand in first person with its own model; third person is {@code ItemInHandLayerMixin}.
 */
@Mixin(ItemInHandRenderer.class)
public abstract class ItemInHandRendererMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ItemInHandRendererMixin() {
    }

    /**
     * Draws a whip held in first person and skips vanilla's flat item. Any other item costs one comparison.
     *
     * @param entity       entity holding the item
     * @param stack        the item
     * @param context      place the item is drawn in
     * @param leftHand     whether it is the left hand, unused
     * @param poseStack    pose stack
     * @param bufferSource render buffers
     * @param light        packed light
     * @param info         callback of the injection
     */
    @Inject(method = "renderItem", at = @At("HEAD"), cancellable = true)
    private void obsidia$renderWhip(LivingEntity entity, ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack poseStack,
                                    MultiBufferSource bufferSource, int light, CallbackInfo info) {
        if (!stack.is(ModItems.WHIP) || !context.firstPerson())
            return;

        HumanoidArm arm = context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND ? HumanoidArm.LEFT : HumanoidArm.RIGHT;

        if (WhipRenderer.renderFirstPerson(entity, stack, arm, poseStack, bufferSource, light))
            info.cancel();
    }
}
