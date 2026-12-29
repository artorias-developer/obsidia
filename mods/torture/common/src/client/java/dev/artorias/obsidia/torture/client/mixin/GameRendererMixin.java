package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.torture.capture.Shackles;
import dev.artorias.obsidia.torture.client.SackOverlay;
import dev.artorias.obsidia.torture.client.render.entity.GallowsPose;
import dev.artorias.obsidia.torture.item.WhipItem;
import dev.artorias.obsidia.torture.registry.ModItems;
import java.util.function.Predicate;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the crosshair of a shackled player off entities, so they can neither hit nor use them, and lets a player with the
 * whip aim at entities as far as it reaches; this version has no attribute for the reach. The server refuses the clicks of
 * a shackled player anyway ({@link Shackles}).
 * Also blurs the world and draws the cloth of a sack over the head of the own player between the world and the HUD
 * ({@link SackOverlay}). Not in the HUD itself, which vanilla leaves out when hidden.
 * Also swings the first-person view of a player hanging from a gallows.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /**
     * Shadow of the game.
     */
    @Shadow
    @Final
    Minecraft minecraft;
    /**
     * Shadow of the camera.
     */
    @Shadow
    @Final
    private Camera mainCamera;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GameRendererMixin() {
    }

    /**
     * Finds no entity under the crosshair of a shackled player; blocks are found as usual.
     *
     * @param viewer   the camera entity
     * @param start    start of the view ray
     * @param end      end of the view ray
     * @param area     searched area
     * @param filter   which entities count
     * @param distance squared length of the ray
     * @param original vanilla's search
     * @return {@code null} for a shackled player, otherwise vanilla's result
     */
    @WrapOperation(method = "pick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/projectile/ProjectileUtil;getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;"))
    private @Nullable EntityHitResult obsidia$reachNoEntity(Entity viewer, Vec3 start, Vec3 end, AABB area, Predicate<Entity> filter, double distance,
                                                            Operation<EntityHitResult> original) {
        return viewer instanceof Player player && Shackles.isShackled(player) ? null
                : original.call(viewer, start, end, area, filter, distance);
    }

    /**
     * Looks farther for an entity when a player with the whip aims at nothing within vanilla's reach. Blocks in the way
     * hide it. Costs an item check per frame, with the whip in hand and nothing under the crosshair also a second search.
     *
     * @param partialTick fraction of the current tick
     * @param info        callback of the injection, unused
     */
    @Inject(method = "pick", at = @At("TAIL"))
    private void obsidia$reachWithWhip(float partialTick, CallbackInfo info) {
        if (!(this.minecraft.getCameraEntity() instanceof Player player) || !player.getMainHandItem().is(ModItems.WHIP)
                || this.minecraft.hitResult == null || this.minecraft.hitResult.getType() != HitResult.Type.MISS || Shackles.isShackled(player))
            return;

        double reach = WhipItem.getReach(player);
        Vec3 start = player.getEyePosition(partialTick);
        Vec3 ray = player.getViewVector(1.0F).scale(reach);
        double distance = player.pick(reach, partialTick, false).getLocation().distanceToSqr(start);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, start, start.add(ray), player.getBoundingBox().expandTowards(ray).inflate(1.0),
                entity -> !entity.isSpectator() && entity.isPickable(), distance);

        if (hit == null)
            return;

        this.minecraft.hitResult = hit;

        if (hit.getEntity() instanceof LivingEntity || hit.getEntity() instanceof ItemFrame)
            this.minecraft.crosshairPickEntity = hit.getEntity();
    }

    /**
     * Turns the first-person view of a player hanging from a gallows with its body: this version draws the level by the
     * angles of the camera, not by its rotation, which {@link CameraMixin} turns. Other players cost a few field reads and
     * type checks per frame.
     *
     * @param partialTick fraction of the current tick
     * @param limit       time the frame may take, unused
     * @param poseStack   pose stack of the view, turned to where the player looks
     * @param info        callback of the injection, unused
     */
    @Inject(method = "renderLevel", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;last()Lcom/mojang/blaze3d/vertex/PoseStack$Pose;",
            ordinal = 1))
    private void obsidia$swingHangedView(float partialTick, long limit, PoseStack poseStack, CallbackInfo info) {
        if (!this.mainCamera.isDetached() && this.mainCamera.getEntity().isPassenger())
            GallowsPose.swingView(poseStack, this.mainCamera.getEntity(), partialTick);
    }

    /**
     * Blurs the world and draws the cloth right before vanilla asks whether the HUD is hidden.
     *
     * @param partialTick fraction of the current tick
     * @param time        time of the frame, unused
     * @param renderLevel whether the world is drawn, unused
     * @param info        callback of the injection, unused
     * @param graphics    GUI graphics of the frame
     */
    @Inject(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;hideGui:Z", ordinal = 0))
    private void obsidia$drawSack(float partialTick, long time, boolean renderLevel, CallbackInfo info, @Local GuiGraphics graphics) {
        SackOverlay.render(graphics, partialTick);
    }
}
