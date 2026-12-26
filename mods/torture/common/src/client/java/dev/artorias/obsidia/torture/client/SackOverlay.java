package dev.artorias.obsidia.torture.client;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Sacks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * Takes the view of the own player while a sack is over their head: the drawn world is blurred, with coarse dark cloth
 * over it, so only light and large dim shapes can be told. Drawn in every camera view and also with the HUD hidden (F1), so the
 * sack cannot be looked around; the HUD, the chat and the screens stay sharp above it. Costs the wearer vanilla's blur and one
 * quad per frame, everybody else a look at the head slot.
 */
public final class SackOverlay {
    private static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/misc/sack_overlay.png");
    private static final int TEXTURE_SIZE = 64;
    private static final int DEPTH = -90;
    private static final String RADIUS_UNIFORM = "Radius";
    private static final float BLUR_SHARE = 0.02F;

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private SackOverlay() {
    }

    /**
     * Blurs the drawn world and draws the cloth over it, repeating its texture at one GUI pixel per texel.
     *
     * @param graphics    GUI graphics of the frame
     * @param blur        vanilla's blur of the background of menus, or {@code null} if it could not be loaded
     * @param partialTick fraction of the current tick
     */
    public static void render(GuiGraphics graphics, @Nullable PostChain blur, float partialTick) {
        LocalPlayer player = Minecraft.getInstance().player;

        if (player == null || player.isSpectator() || !Sacks.isSacked(player))
            return;

        if (blur != null)
            blurWorld(blur, partialTick);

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
     * Blurs what is drawn so far with a radius that is a share of the height of the window, so it hides as much at every
     * resolution, whatever blur the player set for menus; vanilla sets its own radius again before each use.
     *
     * @param blur        vanilla's blur
     * @param partialTick fraction of the current tick
     */
    private static void blurWorld(PostChain blur, float partialTick) {
        RenderTarget target = Minecraft.getInstance().getMainRenderTarget();

        blur.setUniform(RADIUS_UNIFORM, Math.max(1.0F, target.height * BLUR_SHARE));
        blur.process(partialTick);
        target.bindWrite(false);
    }
}
