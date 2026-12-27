package dev.artorias.obsidia.core.client.mixin;

import dev.artorias.obsidia.core.client.ScreenMessages;
import dev.artorias.obsidia.core.client.api.ActionHints;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the in-game HUD that draws the hints on the screen ({@link ActionHints}) and leaves out
 * a message that is drawn above an open window ({@link ScreenMessages}).
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GuiMixin() {
    }

    /**
     * Draws the hints after the hotbar, not after the crosshair, which other mods and siege weapons replace.
     *
     * @param graphics     GUI graphics to draw with
     * @param deltaTracker time of the frame, unused
     * @param info         callback of the injection, unused
     */
    @Inject(method = "renderHotbarAndDecorations", at = @At("TAIL"))
    private void obsidia$drawHints(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo info) {
        ActionHints.render(graphics);
    }

    /**
     * Leaves out a message of the mods above the hotbar while a container screen shows it above its window.
     *
     * @param graphics     GUI graphics, unused
     * @param deltaTracker time of the frame, unused
     * @param info         callback of the injection, cancelled for such a message
     */
    @Inject(method = "renderOverlayMessage", at = @At("HEAD"), cancellable = true)
    private void obsidia$hideMessage(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo info) {
        if (ScreenMessages.isOverScreen())
            info.cancel();
    }
}
