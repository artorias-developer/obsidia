package dev.artorias.obsidia.torture.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.client.render.entity.BurningStakePose;
import dev.artorias.obsidia.torture.client.render.entity.EscapePose;
import dev.artorias.obsidia.torture.client.render.entity.GallowsPose;
import dev.artorias.obsidia.torture.client.render.entity.GuillotinePose;
import dev.artorias.obsidia.torture.client.render.entity.HurtPose;
import dev.artorias.obsidia.torture.client.render.entity.IronMaidenPose;
import dev.artorias.obsidia.torture.client.render.entity.PilloryPose;
import dev.artorias.obsidia.torture.client.render.entity.SackLayer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Bends the clothes of a mob held by a pillory, a guillotine, a gallows, a burning stake or an iron maiden (strays, drowned) like its body, and flinches
 * them with a hurt one held by any of them or by a cage: vanilla poses their separate model again. Their head under a sack is left out.
 */
@Mixin(RenderLayer.class)
public abstract class RenderLayerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private RenderLayerMixin() {
    }

    /**
     * Bends the model of the layer after vanilla posed it. Other entities cost six field reads, five type
     * checks and a look at the head slot.
     *
     * @param parent          unused
     * @param model           model of the layer
     * @param texture         unused
     * @param poseStack       unused
     * @param bufferSource    unused
     * @param light           unused
     * @param entity          the drawn entity
     * @param limbSwing       unused
     * @param limbSwingAmount unused
     * @param ageInTicks      unused
     * @param netHeadYaw      unused
     * @param headPitch       unused
     * @param partialTick     fraction of the current tick
     * @param red             unused
     * @param green           unused
     * @param blue            unused
     * @param info            callback of the injection, unused
     */
    @Inject(method = "coloredCutoutModelCopyLayerRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/model/EntityModel;setupAnim(Lnet/minecraft/world/entity/Entity;FFFFF)V", shift = At.Shift.AFTER))
    private static void obsidia$bendClothes(EntityModel<?> parent, EntityModel<?> model, ResourceLocation texture, PoseStack poseStack,
                                           MultiBufferSource bufferSource, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                           float ageInTicks, float netHeadYaw, float headPitch, float partialTick, float red, float green, float blue, CallbackInfo info) {
        PilloryPose.apply(model, entity);
        GuillotinePose.apply(model, entity);
        GallowsPose.apply(model, entity, partialTick);
        BurningStakePose.apply(model, entity, partialTick);
        IronMaidenPose.apply(model, entity);
        EscapePose.apply(model, entity, partialTick);
        HurtPose.apply(model, entity, partialTick);
        SackLayer.hideHead(model, entity);
    }

    /**
     * Gives the model of the layer its rest pose back.
     *
     * @param parent          unused
     * @param model           model of the layer
     * @param texture         unused
     * @param poseStack       unused
     * @param bufferSource    unused
     * @param light           unused
     * @param entity          the drawn entity
     * @param limbSwing       unused
     * @param limbSwingAmount unused
     * @param ageInTicks      unused
     * @param netHeadYaw      unused
     * @param headPitch       unused
     * @param partialTick     fraction of the current tick
     * @param red             unused
     * @param green           unused
     * @param blue            unused
     * @param info            callback of the injection, unused
     */
    @Inject(method = "coloredCutoutModelCopyLayerRender", at = @At("TAIL"))
    private static void obsidia$restoreClothes(EntityModel<?> parent, EntityModel<?> model, ResourceLocation texture, PoseStack poseStack,
                                           MultiBufferSource bufferSource, int light, LivingEntity entity, float limbSwing, float limbSwingAmount,
                                           float ageInTicks, float netHeadYaw, float headPitch, float partialTick, float red, float green, float blue, CallbackInfo info) {
        PilloryPose.restore(model, entity);
        GuillotinePose.restore(model, entity);
        GallowsPose.restore(model, entity);
        BurningStakePose.restore(model, entity);
        IronMaidenPose.restore(model, entity);
        HurtPose.restore(model, entity, partialTick);
        EscapePose.restore(model, entity, partialTick);
        SackLayer.restoreHead(model, entity);
    }
}
