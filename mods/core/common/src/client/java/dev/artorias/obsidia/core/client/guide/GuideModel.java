package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A model shown in a guide, standing on the origin. It is drawn by the renderer the game draws it with in the world, so it always
 * looks the same as there.
 */
public interface GuideModel {
    /**
     * Returns how far the model reaches from its middle to any side.
     *
     * @return radius in blocks
     */
    float getRadius();

    /**
     * Returns the height of the model.
     *
     * @return height in blocks
     */
    float getHeight();

    /**
     * Returns how much larger than usual the model may be drawn; for things much smaller than a block.
     *
     * @return factor, 1 for usual
     */
    default float getMagnification() {
        return 1.0F;
    }

    /**
     * Draws the model and everything gathered in the buffers.
     *
     * @param poseStack pose stack at the middle of the bottom of the model, in blocks with y upwards
     * @param source    render buffers, left empty
     */
    void render(PoseStack poseStack, MultiBufferSource.BufferSource source);

    /**
     * Creates the picture of an entity standing still.
     *
     * @param type   type of the entity
     * @param radius how far it reaches from its middle, in blocks
     * @param height its height, in blocks
     * @return the model
     */
    static GuideModel entity(EntityType<?> type, float radius, float height) {
        return new EntityGuideModel(type, radius, height);
    }

    /**
     * Creates the picture of a block drawn by a block entity renderer.
     *
     * @param <T>     type of the block
     * @param block   the block
     * @param state   its state, of the part that has the block entity
     * @param middleX x of the middle of the whole model, from the corner of the block
     * @param middleZ z of the middle of the whole model, from the corner of the block
     * @param radius  how far it reaches from its middle, in blocks
     * @param height  its height, in blocks
     * @return the model
     */
    static <T extends EntityBlock> GuideModel blockEntity(T block, BlockState state, float middleX, float middleZ, float radius, float height) {
        return new BlockEntityGuideModel(block, state, middleX, middleZ, radius, height);
    }

    /**
     * Creates the picture of an item with a model of its own, as large as that model.
     *
     * @param stack the item
     * @return the model
     */
    static GuideModel item(ItemStack stack) {
        return new ItemGuideModel(stack);
    }
}
