package dev.artorias.obsidia.torture.client;

import com.google.gson.JsonSyntaxException;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Sacks;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

/**
 * Takes the view of the own player while a sack is over their head: the drawn world is blurred, with coarse dark cloth
 * over it, so only light and large dim shapes can be told. Drawn in every camera view and also with the HUD hidden (F1), so the
 * sack cannot be looked around; the HUD, the chat and the screens stay sharp above it. This version has no blur of menus, so
 * the mod brings its own post effect ({@link #BLUR}), loaded when the sack goes on and freed when it comes off. Costs the
 * wearer the blur and one quad per frame, everybody else a look at the head slot.
 */
public final class SackOverlay {
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/misc/sack_overlay.png");
    private static final int TEXTURE_SIZE = 64;
    private static final int DEPTH = -90;
    private static final ResourceLocation BLUR = ObsidiaTorture.REGISTRAR.id("shaders/post/sack_blur.json");
    private static final String BLUR_TARGET = "swap";
    @Nullable
    private static PostChain blur;
    private static boolean blurFailed;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private SackOverlay() {
    }

    /**
     * Blurs the drawn world and draws the cloth over it, repeating its texture at one GUI pixel per texel.
     *
     * @param graphics    GUI graphics of the frame
     * @param partialTick fraction of the current tick
     */
    public static void render(GuiGraphics graphics, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;

        if (player == null || player.isSpectator() || !Sacks.isSacked(player)) {
            freeBlur();
            return;
        }

        blurWorld(partialTick);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.blit(TEXTURE, 0, 0, DEPTH, 0.0F, 0.0F, graphics.guiWidth(), graphics.guiHeight(), TEXTURE_SIZE, TEXTURE_SIZE);
        RenderSystem.disableBlend();
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    /**
     * Blurs what is drawn so far. The shader takes its radius as a share of the height of the window, so it hides as much at
     * every resolution. It reads between two pixels to halve its samples, so both targets are filtered linearly meanwhile.
     *
     * @param partialTick fraction of the current tick
     */
    private static void blurWorld(float partialTick) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();
        PostChain chain = getBlur(target);

        if (chain == null)
            return;

        int filter = target.filterMode;

        RenderSystem.disableBlend();
        RenderSystem.disableDepthTest();
        RenderSystem.resetTextureMatrix();
        target.setFilterMode(GL11.GL_LINEAR);
        chain.process(partialTick);
        target.setFilterMode(filter);
        target.bindWrite(true);
    }

    /**
     * Returns the blur at the size of the window, loaded on the first call. If it cannot be loaded, only the cloth is drawn
     * until the sack comes off.
     *
     * @param target the drawn world
     * @return the blur, or {@code null} if it could not be loaded
     */
    private static @Nullable PostChain getBlur(RenderTarget target) {
        if (blurFailed)
            return null;

        if (blur == null) {
            Minecraft minecraft = Minecraft.getInstance();

            try {
                blur = new PostChain(minecraft.getTextureManager(), minecraft.getResourceManager(), target, BLUR);
            } catch (IOException | JsonSyntaxException exception) {
                blurFailed = true;
                ObsidiaCore.LOGGER.warn("Could not load the blur of the sack", exception);
                return null;
            }
        }

        RenderTarget swap = blur.getTempTarget(BLUR_TARGET);

        if (swap.width != target.width || swap.height != target.height || swap.filterMode != GL11.GL_LINEAR) {
            blur.resize(target.width, target.height);
            swap.setFilterMode(GL11.GL_LINEAR);
        }

        return blur;
    }

    /**
     * Frees the blur once the sack is off or the world is left. Runs on the render thread.
     */
    public static void freeBlur() {
        blurFailed = false;

        if (blur == null)
            return;

        blur.close();
        blur = null;
    }
}
