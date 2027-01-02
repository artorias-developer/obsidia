package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Picture of a block that a block entity renderer draws. The block entity exists only for the picture and is never placed.
 */
final class BlockEntityGuideModel implements GuideModel {
    private final EntityBlock block;
    private final BlockState state;
    private final float middleX;
    private final float middleZ;
    private final float radius;
    private final float height;
    private @Nullable BlockEntity blockEntity;

    /**
     * Creates the picture.
     *
     * @param block   the block
     * @param state   its state, of the part that has the block entity
     * @param middleX x of the middle of the whole model, from the corner of the block
     * @param middleZ z of the middle of the whole model, from the corner of the block
     * @param radius  how far it reaches from its middle, in blocks
     * @param height  its height, in blocks
     */
    BlockEntityGuideModel(EntityBlock block, BlockState state, float middleX, float middleZ, float radius, float height) {
        this.block = block;
        this.state = state;
        this.middleX = middleX;
        this.middleZ = middleZ;
        this.radius = radius;
        this.height = height;
    }

    /**
     * Returns how far the block reaches from its middle.
     *
     * @return radius in blocks
     */
    @Override
    public float getRadius() {
        return this.radius;
    }

    /**
     * Returns the height of the block.
     *
     * @return height in blocks
     */
    @Override
    public float getHeight() {
        return this.height;
    }

    /**
     * Draws the block, lit like the player in the inventory.
     *
     * @param poseStack pose stack at the middle of the bottom of the model
     * @param source    render buffers, left empty
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource.BufferSource source) {
        Minecraft minecraft = Minecraft.getInstance();

        if (this.blockEntity == null && minecraft.level != null) {
            this.blockEntity = this.block.newBlockEntity(BlockPos.ZERO, this.state);

            if (this.blockEntity != null)
                this.blockEntity.setLevel(minecraft.level);
        }

        if (this.blockEntity == null)
            return;

        Lighting.setupForEntityInInventory();
        poseStack.translate(-this.middleX, 0.0F, -this.middleZ);
        minecraft.getBlockEntityRenderDispatcher().renderItem(this.blockEntity, poseStack, source, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        source.endBatch();
        Lighting.setupFor3DItems();
    }
}
