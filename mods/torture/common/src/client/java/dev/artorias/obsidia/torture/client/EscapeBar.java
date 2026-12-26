package dev.artorias.obsidia.torture.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Bar above the hotbar that fills while the own player holds the sneak key to get out of a prison block, drawn with
 * vanilla's jump bar at its place.
 */
public final class EscapeBar {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("hud/jump_bar_background");
    private static final ResourceLocation PROGRESS = ResourceLocation.withDefaultNamespace("hud/jump_bar_progress");
    private static final int WIDTH = 182;
    private static final int HEIGHT = 5;
    private static final int BOTTOM = 29;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private EscapeBar() {
    }

    /**
     * Returns the seat the own player is trying to leave.
     *
     * @return the seat, or {@code null} without an attempt
     */
    public static @Nullable PrisonSeatEntity getSeat() {
        LocalPlayer player = Minecraft.getInstance().player;

        return player != null && player.getVehicle() instanceof PrisonSeatEntity seat && seat.isStruggling() ? seat : null;
    }

    /**
     * Draws the bar during an attempt.
     *
     * @param graphics    GUI graphics to draw with
     * @param partialTick fraction of the current tick
     */
    public static void render(GuiGraphics graphics, float partialTick) {
        PrisonSeatEntity seat = getSeat();

        if (seat == null)
            return;

        int left = (graphics.guiWidth() - WIDTH) / 2;
        int top = graphics.guiHeight() - BOTTOM;
        int filled = Math.round(seat.getStruggleProgress(partialTick) * WIDTH);

        RenderSystem.enableBlend();
        graphics.blitSprite(BACKGROUND, left, top, WIDTH, HEIGHT);

        if (filled > 0)
            graphics.blitSprite(PROGRESS, WIDTH, HEIGHT, 0, 0, left, top, filled, HEIGHT);

        RenderSystem.disableBlend();
    }
}
