package dev.artorias.obsidia.core.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.artorias.obsidia.core.client.api.ActionHints;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.SubtitleOverlay;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Client mixin into the subtitles in the lower right corner that lifts them above the hints there ({@link ActionHints}).
 */
@Mixin(SubtitleOverlay.class)
public abstract class SubtitleOverlayMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private SubtitleOverlayMixin() {
    }

    /**
     * Draws the subtitles higher while the hints below would reach into them.
     *
     * @param graphics GUI graphics to draw with
     * @param original draws the subtitles
     */
    @WrapMethod(method = "render")
    private void obsidia$liftSubtitles(GuiGraphics graphics, Operation<Void> original) {
        int lift = ActionHints.getSubtitleLift();

        if (lift == 0) {
            original.call(graphics);
            return;
        }

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, -lift, 0.0F);
        original.call(graphics);
        graphics.pose().popPose();
    }
}
