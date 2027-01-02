package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Picture of an item with a model made of cubes, such as a piece of furniture. Its size is measured once from the baked model.
 */
final class ItemGuideModel implements GuideModel {
    private static final int VERTICES = 4;
    private static final float ITEM_MIDDLE = 0.5F;
    private static final float MAGNIFICATION = 2.0F;

    private final ItemStack stack;
    private final BakedModel model;
    private final float middleX;
    private final float middleZ;
    private final float bottom;
    private final float radius;
    private final float height;

    /**
     * Creates the picture and measures the model.
     *
     * @param stack the item
     */
    ItemGuideModel(ItemStack stack) {
        float[] low = {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE};
        float[] high = {-Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE};

        this.stack = stack;
        this.model = Minecraft.getInstance().getItemRenderer().getModel(stack, null, null, 0);

        for (BakedQuad quad : getQuads(this.model)) {
            int[] vertices = quad.getVertices();
            int stride = vertices.length / VERTICES;

            for (int vertex = 0; vertex < VERTICES; vertex++) {
                for (int axis = 0; axis < low.length; axis++) {
                    float value = Float.intBitsToFloat(vertices[vertex * stride + axis]);

                    low[axis] = Math.min(low[axis], value);
                    high[axis] = Math.max(high[axis], value);
                }
            }
        }

        if (low[0] > high[0]) {
            low = new float[3];
            high = new float[]{1.0F, 1.0F, 1.0F};
        }

        this.middleX = (low[0] + high[0]) / 2.0F;
        this.middleZ = (low[2] + high[2]) / 2.0F;
        this.bottom = low[1];
        this.radius = Mth.sqrt(Mth.square(high[0] - low[0]) + Mth.square(high[2] - low[2])) / 2.0F;
        this.height = high[1] - low[1];
    }

    /**
     * Collects the faces of a model.
     *
     * @param model the model
     * @return faces at the sides of the block and all others
     */
    private static List<BakedQuad> getQuads(BakedModel model) {
        RandomSource random = RandomSource.create(0L);
        List<BakedQuad> quads = new ArrayList<>(model.getQuads(null, null, random));

        for (Direction side : Direction.values()) {
            quads.addAll(model.getQuads(null, side, random));
        }

        return quads;
    }

    /**
     * Returns half the diagonal of the model.
     *
     * @return radius in blocks
     */
    @Override
    public float getRadius() {
        return this.radius;
    }

    /**
     * Returns the height of the model.
     *
     * @return height in blocks
     */
    @Override
    public float getHeight() {
        return this.height;
    }

    /**
     * Lets small items, such as a folded cloth, fill the picture.
     *
     * @return factor
     */
    @Override
    public float getMagnification() {
        return MAGNIFICATION;
    }

    /**
     * Draws the model as it is, without the pose it has in the hand or in a slot.
     *
     * @param poseStack pose stack at the middle of the bottom of the model
     * @param source    render buffers, left empty
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource.BufferSource source) {
        poseStack.translate(ITEM_MIDDLE - this.middleX, ITEM_MIDDLE - this.bottom, ITEM_MIDDLE - this.middleZ);
        Minecraft.getInstance().getItemRenderer().render(this.stack, ItemDisplayContext.NONE, false, poseStack, source, LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, this.model);
        source.endBatch();
    }
}
