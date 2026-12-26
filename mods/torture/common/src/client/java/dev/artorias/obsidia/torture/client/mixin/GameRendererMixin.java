package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.artorias.obsidia.torture.client.SackOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Blurs the world and draws the cloth of a sack over the head of the own player between the world and the HUD ({@link SackOverlay}). Not in
 * the HUD itself, whose overlays vanilla leaves out with the HUD hidden and outside first person.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    /**
     * Shadow of vanilla's blur of the background of menus, resized and reloaded by vanilla.
     */
    @Shadow
    @Nullable
    private PostChain blurEffect;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GameRendererMixin() {
    }

    /**
     * Blurs the world and draws the cloth right before the HUD.
     *
     * @param deltaTracker time of the frame
     * @param renderLevel  whether the world is drawn, unused
     * @param info         callback of the injection, unused
     * @param graphics     GUI graphics of the frame
     */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;render(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/DeltaTracker;)V"))
    private void obsidia$drawSack(DeltaTracker deltaTracker, boolean renderLevel, CallbackInfo info, @Local GuiGraphics graphics) {
        SackOverlay.render(graphics, this.blurEffect, deltaTracker.getGameTimeDeltaPartialTick(false));
    }
}
