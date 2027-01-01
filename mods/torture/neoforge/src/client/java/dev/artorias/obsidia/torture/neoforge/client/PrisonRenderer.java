package dev.artorias.obsidia.torture.neoforge.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Draws a prison with its common renderer. NeoForge skips a block entity whose box is out of view and takes the box of a single
 * block by default, so a guillotine would vanish when its main part leaves the screen; this renderer gives a box that holds the
 * whole prison.
 *
 * @param <E>      block entity class
 * @param renderer the common renderer
 */
public record PrisonRenderer<E extends BlockEntity>(BlockEntityRenderer<E> renderer) implements BlockEntityRenderer<E> {
    private static final double REACH = 5.0;

    /**
     * Draws the prison.
     *
     * @param prison       block entity of the main part
     * @param partialTick  fraction of the current tick
     * @param poseStack    pose stack at the corner of the block
     * @param bufferSource render buffers
     * @param light        packed light
     * @param overlay      packed overlay
     */
    @Override
    public void render(E prison, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int light, int overlay) {
        this.renderer.render(prison, partialTick, poseStack, bufferSource, light, overlay);
    }

    /**
     * Asks the common renderer whether the prison is drawn while its chunk section is out of view.
     *
     * @param prison block entity of the main part
     * @return the answer of the common renderer
     */
    @Override
    public boolean shouldRenderOffScreen(E prison) {
        return this.renderer.shouldRenderOffScreen(prison);
    }

    /**
     * Returns the view distance of the common renderer.
     *
     * @return the distance in blocks
     */
    @Override
    public int getViewDistance() {
        return this.renderer.getViewDistance();
    }

    /**
     * Asks the common renderer whether the prison is near enough to be drawn.
     *
     * @param prison block entity of the main part
     * @param camera position of the camera
     * @return the answer of the common renderer
     */
    @Override
    public boolean shouldRender(E prison, Vec3 camera) {
        return this.renderer.shouldRender(prison, camera);
    }

    /**
     * Returns a box that holds every part of the prison, whichever way it faces.
     *
     * @param prison block entity of the main part
     * @return the box
     */
    @Override
    public AABB getRenderBoundingBox(E prison) {
        return new AABB(prison.getBlockPos()).inflate(REACH);
    }
}
