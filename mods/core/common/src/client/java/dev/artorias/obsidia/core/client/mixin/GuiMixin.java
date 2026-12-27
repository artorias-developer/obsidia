package dev.artorias.obsidia.core.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.artorias.obsidia.core.client.ScreenMessages;
import dev.artorias.obsidia.core.client.api.ActionHints;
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
     * Draws the hints after the hotbar, before the effects, not after the crosshair, which other mods and siege weapons
     * replace.
     *
     * @param graphics    GUI graphics to draw with
     * @param partialTick fraction of the current tick, unused
     * @param info        callback of the injection, unused
     */
    @Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;renderEffects(Lnet/minecraft/client/gui/GuiGraphics;)V"))
    private void obsidia$drawHints(GuiGraphics graphics, float partialTick, CallbackInfo info) {
        ActionHints.render(graphics);
    }

    /**
     * Leaves out a message of the mods above the hotbar while a container screen shows it above its window. This version
     * draws the message inside {@code render}, after its first look at the time left.
     *
     * @param time how long the message still shows, in ticks
     * @return 0 for such a message, otherwise vanilla's time
     */
    @ModifyExpressionValue(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/Gui;overlayMessageTime:I", ordinal = 0))
    private int obsidia$hideMessage(int time) {
        return time > 0 && ScreenMessages.isOverScreen() ? 0 : time;
    }
}
