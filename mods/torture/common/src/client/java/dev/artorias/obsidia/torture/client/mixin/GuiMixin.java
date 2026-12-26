package dev.artorias.obsidia.torture.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.client.EscapeBar;
import net.minecraft.client.DeltaTracker;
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
    @ModifyReturnValue(method = "isExperienceBarVisible", at = @At("RETURN"))
    private boolean obsidia$hideExperience(boolean visible) {
        return visible && EscapeBar.getSeat() == null;
    }

    /**
     * Draws the bar after the hotbar. Costs a field read and a type check per frame.
     *
     * @param graphics     GUI graphics to draw with
     * @param deltaTracker time of the frame
     * @param info         callback of the injection, unused
     */
    @Inject(method = "renderHotbarAndDecorations", at = @At("TAIL"))
    private void obsidia$drawEscape(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo info) {
        EscapeBar.render(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
    }
}
