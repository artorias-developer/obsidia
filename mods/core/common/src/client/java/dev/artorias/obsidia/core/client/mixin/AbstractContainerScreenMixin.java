package dev.artorias.obsidia.core.client.mixin;

import dev.artorias.obsidia.core.client.ScreenMessages;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the screens of containers that draws the messages of the mods above their window
 * ({@link ScreenMessages}).
 */
@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin {
    /**
     * Top edge of the window on the screen.
     */
    @Shadow
    protected int topPos;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private AbstractContainerScreenMixin() {
    }

    /**
     * Draws the message after the window and its items.
     *
     * @param graphics    GUI graphics to draw with
     * @param mouseX      cursor position, unused
     * @param mouseY      cursor position, unused
     * @param partialTick time since the last tick
     * @param info        callback of the injection, unused
     */
    @Inject(method = "render", at = @At("TAIL"))
    private void obsidia$drawMessage(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
        ScreenMessages.render(graphics, this.topPos);
    }
}
