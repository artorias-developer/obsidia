package dev.artorias.obsidia.core.client.guide;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Picture of an entity. The entity exists only for the picture: it is created when first drawn, never added to the level and never
 * ticks.
 */
final class EntityGuideModel implements GuideModel {
    private final EntityType<?> type;
    private final float radius;
    private final float height;
    private @Nullable Entity entity;

    /**
     * Creates the picture.
     *
     * @param type   type of the entity
     * @param radius how far it reaches from its middle, in blocks
     * @param height its height, in blocks
     */
    EntityGuideModel(EntityType<?> type, float radius, float height) {
        this.type = type;
        this.radius = radius;
        this.height = height;
    }

    /**
     * Returns how far the entity reaches from its middle.
     *
     * @return radius in blocks
     */
    @Override
    public float getRadius() {
        return this.radius;
    }

    /**
     * Returns the height of the entity.
     *
     * @return height in blocks
     */
    @Override
    public float getHeight() {
        return this.height;
    }

    /**
     * Draws the entity without its shadow and hitbox, lit like the player in the inventory.
     *
     * @param poseStack pose stack at the feet of the entity
     * @param source    render buffers, left empty
     */
    @Override
    public void render(PoseStack poseStack, MultiBufferSource.BufferSource source) {
        Minecraft minecraft = Minecraft.getInstance();

        if (this.entity == null && minecraft.level != null)
            this.entity = this.type.create(minecraft.level);

        if (this.entity == null)
            return;

        EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
        boolean hitboxes = dispatcher.shouldRenderHitBoxes();

        Lighting.setupForEntityInInventory();
        dispatcher.setRenderShadow(false);
        dispatcher.setRenderHitBoxes(false);
        dispatcher.render(this.entity, 0.0, 0.0, 0.0, 0.0F, 1.0F, poseStack, source, LightTexture.FULL_BRIGHT);
        source.endBatch();
        dispatcher.setRenderHitBoxes(hitboxes);
        dispatcher.setRenderShadow(true);
        Lighting.setupFor3DItems();
    }
}
