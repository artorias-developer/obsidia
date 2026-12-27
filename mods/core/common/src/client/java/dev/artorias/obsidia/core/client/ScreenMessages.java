package dev.artorias.obsidia.core.client;

import dev.artorias.obsidia.core.client.mixin.GuiAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;

/**
 * Messages of the mods above the hotbar while a container screen is open: its window covers that place, so they are
 * drawn above the window instead. Messages of vanilla and other mods stay as they are. Costs a look at two fields per
 * frame while nothing is shown.
 */
public final class ScreenMessages {
    private static final String KEY_PREFIX = "message.obsidia_";
    private static final int ABOVE_WINDOW = 40;
    private static final int MIN_Y = 4;
    private static final float Z = 400.0F;
    private static final int OPAQUE = 255;
    private static final float FADE_TICKS = 20.0F;
    private static final int MIN_ALPHA = 8;

    /**
     * Prevents instantiation; the class only holds static drawing.
     */
    private ScreenMessages() {
    }

    /**
     * Tells whether the current message is drawn above the window of an open screen, so the HUD leaves it out.
     *
     * @return {@code true} for a message of the mods over a container screen
     */
    public static boolean isOverScreen() {
        return Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> && getMessage() != null;
    }

    /**
     * Draws the current message of the mods above a window, higher than the tabs of the creative inventory, fading like
     * vanilla's.
     *
     * @param graphics  GUI graphics to draw with
     * @param windowTop top edge of the window
     */
    public static void render(GuiGraphics graphics, int windowTop) {
        Component message = getMessage();

        if (message == null)
            return;

        Minecraft minecraft = Minecraft.getInstance();
        float left = ((GuiAccessor) minecraft.gui).obsidia$getOverlayMessageTime() - minecraft.getTimer().getGameTimeDeltaPartialTick(false);
        int alpha = Math.min((int) (left * OPAQUE / FADE_TICKS), OPAQUE);

        if (alpha <= MIN_ALPHA)
            return;

        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, Z);
        graphics.drawCenteredString(minecraft.font, message, graphics.guiWidth() / 2, Math.max(windowTop - ABOVE_WINDOW, MIN_Y),
                FastColor.ARGB32.color(alpha, -1));
        graphics.pose().popPose();
    }

    /**
     * Returns the message above the hotbar if it still shows and belongs to one of the mods.
     *
     * @return the message, or {@code null}
     */
    private static @Nullable Component getMessage() {
        GuiAccessor gui = (GuiAccessor) Minecraft.getInstance().gui;

        if (gui.obsidia$getOverlayMessageTime() <= 0)
            return null;

        Component message = gui.obsidia$getOverlayMessage();

        return message != null && message.getContents() instanceof TranslatableContents contents && contents.getKey().startsWith(KEY_PREFIX)
                ? message : null;
    }
}
