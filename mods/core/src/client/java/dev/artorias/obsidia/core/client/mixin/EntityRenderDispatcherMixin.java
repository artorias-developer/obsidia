package dev.artorias.obsidia.core.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.model.EntityShape;
import dev.artorias.obsidia.core.model.ShapedEntity;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the entity render dispatcher: the debug hitbox view (F3 + B) shows the hitboxes of a shaped entity
 * instead of its own box, so what is drawn is what projectiles, the aim and moving entities meet.
 */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityRenderDispatcherMixin() {
    }

    /**
     * Draws every edge of every hitbox of a shaped entity in white and skips vanilla's box and view line.
     *
     * @param poseStack   pose stack placed at the entity's drawn position
     * @param buffer      line buffer of the debug view
     * @param entity      entity whose hitbox is drawn
     * @param partialTick fraction of the current tick, unused
     * @param red         red of vanilla's box, unused
     * @param green       green of vanilla's box, unused
     * @param blue        blue of vanilla's box, unused
     * @param info        callback, cancelled for a shaped entity
     */
    @Inject(method = "renderHitbox", at = @At("HEAD"), cancellable = true)
    private static void obsidia$renderShape(PoseStack poseStack, VertexConsumer buffer, Entity entity, float partialTick, float red, float green,
                                            float blue, CallbackInfo info) {
        if (!(entity instanceof ShapedEntity shaped))
            return;

        EntityShape shape = shaped.getShape();
        PoseStack.Pose pose = poseStack.last();

        for (int hitbox = 0; hitbox < shape.size(); hitbox++) {
            for (int corner = 0; corner < 8; corner++) {
                for (int axis = 0; axis < 3; axis++) {
                    int other = corner | 1 << axis;

                    if (other != corner)
                        obsidia$drawEdge(buffer, pose, shape, entity, hitbox, corner, other);
                }
            }
        }

        info.cancel();
    }

    /**
     * Draws one edge of a hitbox.
     *
     * @param buffer line buffer
     * @param pose   current pose
     * @param shape  placed hitboxes
     * @param entity entity the hitboxes belong to; the edge is drawn relative to its position
     * @param hitbox index of the hitbox
     * @param from   corner the edge starts at
     * @param to     corner the edge ends at
     */
    @Unique
    private static void obsidia$drawEdge(VertexConsumer buffer, PoseStack.Pose pose, EntityShape shape, Entity entity, int hitbox, int from, int to) {
        float x1 = (float) (shape.corner(hitbox, from, 0) - entity.getX());
        float y1 = (float) (shape.corner(hitbox, from, 1) - entity.getY());
        float z1 = (float) (shape.corner(hitbox, from, 2) - entity.getZ());
        float x2 = (float) (shape.corner(hitbox, to, 0) - entity.getX());
        float y2 = (float) (shape.corner(hitbox, to, 1) - entity.getY());
        float z2 = (float) (shape.corner(hitbox, to, 2) - entity.getZ());
        float length = Mth.sqrt((x2 - x1) * (x2 - x1) + (y2 - y1) * (y2 - y1) + (z2 - z1) * (z2 - z1));

        if (length <= 0.0F)
            return;

        float nx = (x2 - x1) / length;
        float ny = (y2 - y1) / length;
        float nz = (z2 - z1) / length;

        buffer.addVertex(pose, x1, y1, z1).setColor(1.0F, 1.0F, 1.0F, 1.0F).setNormal(pose, nx, ny, nz);
        buffer.addVertex(pose, x2, y2, z2).setColor(1.0F, 1.0F, 1.0F, 1.0F).setNormal(pose, nx, ny, nz);
    }
}
