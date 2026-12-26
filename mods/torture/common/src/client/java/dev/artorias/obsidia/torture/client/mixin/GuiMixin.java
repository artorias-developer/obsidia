package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.artorias.obsidia.torture.client.EscapeBar;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows the bar of an attempt to get out of a prison block ({@link EscapeBar}) in place of the experience bar.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GuiMixin() {
    }

    /**
     * Hides the experience bar and level during an attempt, like vanilla does on a horse.
     *
     * @param visible vanilla's answer
     * @return {@code false} during an attempt, otherwise vanilla's answer
     */
    @ModifyExpressionValue(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;hasExperience()Z"))
    private boolean obsidia$hideExperience(boolean visible) {
        return visible && EscapeBar.getSeat() == null;
    }

    /**
     * Draws the bar after the hotbar, where vanilla looks for the jump bar of a mount. Costs a field read and a type check
     * per frame.
     *
     * @param graphics    GUI graphics to draw with
     * @param partialTick fraction of the current tick
     * @param info        callback of the injection, unused
     */
    @Inject(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;jumpableVehicle()Lnet/minecraft/world/entity/PlayerRideableJumping;"))
    private void obsidia$drawEscape(GuiGraphics graphics, float partialTick, CallbackInfo info) {
        EscapeBar.render(graphics, partialTick);
    }
}
