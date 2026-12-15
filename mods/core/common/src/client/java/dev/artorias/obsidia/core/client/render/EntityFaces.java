package dev.artorias.obsidia.core.client.render;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.model.HeadedModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

/**
 * Flat face of an entity for the HUD: a player's from the skin, like vanilla's player list, a mob's cut from the front
 * of the head of its own model (with the nose or snout on it) and its own texture, so mobs of other mods work too. The
 * cut is computed once per entity type and renderer (a resource reload creates new renderers); drawing it afterwards is
 * one small draw call. Layers drawn over a mob (clothes, armor) are left out.
 */
public final class EntityFaces {
    private static final float EPSILON = 1.0E-4F;
    private static final float FRONT_NORMAL = -0.999F;
    private static final int QUAD_CORNERS = 4;
    private static final Map<EntityType<?>, Face> FACES = new HashMap<>();

    /**
     * Prevents instantiation; the class only holds static methods.
     */
    private EntityFaces() {
    }

    /**
     * Draws the face of an entity as a square. Nothing is drawn for an entity whose model has no head.
     *
     * @param graphics GUI graphics to draw with
     * @param entity   the entity
     * @param x        left edge
     * @param y        top edge
     * @param size     side of the square in GUI pixels
     */
    public static void draw(GuiGraphics graphics, LivingEntity entity, int x, int y, int size) {
        if (entity instanceof AbstractClientPlayer player) {
            PlayerFaceRenderer.draw(graphics, player.getSkinTextureLocation(), x, y, size);
            return;
        }

        EntityRenderer<? super LivingEntity> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
        Face face = FACES.get(entity.getType());

        if (face == null || face.renderer() != renderer) {
            face = new Face(renderer, cutFace(renderer));
            FACES.put(entity.getType(), face);
        }

        if (face.quads().isEmpty())
            return;

        RenderSystem.setShaderTexture(0, renderer.getTextureLocation(entity));
        RenderSystem.setShader(GameRenderer::getPositionTexShader);

        Matrix4f pose = graphics.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();

        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);

        for (Quad quad : face.quads()) {
            float left = x + quad.left() * size;
            float right = x + quad.right() * size;
            float top = y + quad.top() * size;
            float bottom = y + quad.bottom() * size;

            buffer.vertex(pose, left, top, 0.0F).uv(quad.u0(), quad.v0()).endVertex();
            buffer.vertex(pose, left, bottom, 0.0F).uv(quad.u0(), quad.v1()).endVertex();
            buffer.vertex(pose, right, bottom, 0.0F).uv(quad.u1(), quad.v1()).endVertex();
            buffer.vertex(pose, right, top, 0.0F).uv(quad.u1(), quad.v0()).endVertex();
        }

        RenderSystem.enableBlend();
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.disableBlend();
    }

    /**
     * Cuts the face out of the model of a renderer. Humanoid models keep the outer layer of the head (the jaw of an
     * enderman) beside it, not in it.
     *
     * @param renderer renderer of the entity
     * @return the front sides of the head in a square, empty for a model without a head
     */
    private static List<Quad> cutFace(EntityRenderer<?> renderer) {
        if (!(renderer instanceof LivingEntityRenderer<?, ?> living) || !(living.getModel() instanceof HeadedModel model))
            return List.of();

        return model instanceof HumanoidModel<?> humanoid ? cutFace(List.of(humanoid.head, humanoid.hat)) : cutFace(List.of(model.getHead()));
    }

    /**
     * Cuts the face out of a head: the front sides of its visible parts and their children in their
     * rest pose, farthest first, limited to a square at the bottom of the first one.
     *
     * @param heads parts of the head, the head itself first
     * @return the front sides in the square, empty for a head without any
     */
    private static List<Quad> cutFace(List<ModelPart> heads) {
        List<ModelPart> parts = heads.stream().flatMap(ModelPart::getAllParts).toList();
        List<PartPose> poses = parts.stream().map(ModelPart::storePose).toList();
        FrontCollector front = new FrontCollector();

        parts.forEach(ModelPart::resetPose);
        heads.forEach(head -> head.render(new PoseStack(), front, 0, OverlayTexture.NO_OVERLAY, 1.0F, 1.0F, 1.0F, 1.0F));

        for (int index = 0; index < parts.size(); index++) {
            parts.get(index).loadPose(poses.get(index));
        }

        if (front.quads.isEmpty())
            return List.of();

        Quad base = front.quads.get(0);
        float side = Math.min(base.right() - base.left(), base.bottom() - base.top());
        float left = (base.left() + base.right() - side) / 2.0F;
        float top = base.bottom() - side;

        return front.quads.stream()
                .sorted(Comparator.comparingDouble(Quad::depth).reversed())
                .map(quad -> quad.cut(left, top, side))
                .filter(quad -> quad.right() - quad.left() > EPSILON && quad.bottom() - quad.top() > EPSILON)
                .toList();
    }

    /**
     * Face cut from the model of one renderer.
     *
     * @param renderer the renderer the face was cut from
     * @param quads    front sides in a square from 0 to 1, farthest first
     */
    private record Face(EntityRenderer<?> renderer, List<Quad> quads) {
    }

    /**
     * Front side of a model cube: a rectangle seen from the front and its part of the texture.
     *
     * @param left   left edge
     * @param top    top edge
     * @param right  right edge
     * @param bottom bottom edge
     * @param depth  distance from the viewer
     * @param u0     texture u at the left edge
     * @param v0     texture v at the top edge
     * @param u1     texture u at the right edge
     * @param v1     texture v at the bottom edge
     */
    private record Quad(float left, float top, float right, float bottom, float depth, float u0, float v0, float u1, float v1) {
        /**
         * Cuts the rectangle to a square and measures it in sides of the square.
         *
         * @param squareLeft left edge of the square
         * @param squareTop  top edge of the square
         * @param side       side of the square
         * @return the part inside the square, of no or negative size if it lies outside
         */
        private Quad cut(float squareLeft, float squareTop, float side) {
            float newLeft = Math.max(this.left, squareLeft);
            float newTop = Math.max(this.top, squareTop);
            float newRight = Math.min(this.right, squareLeft + side);
            float newBottom = Math.min(this.bottom, squareTop + side);

            return new Quad((newLeft - squareLeft) / side, (newTop - squareTop) / side, (newRight - squareLeft) / side,
                    (newBottom - squareTop) / side, this.depth,
                    Mth.map(newLeft, this.left, this.right, this.u0, this.u1), Mth.map(newTop, this.top, this.bottom, this.v0, this.v1),
                    Mth.map(newRight, this.left, this.right, this.u0, this.u1), Mth.map(newBottom, this.top, this.bottom, this.v0, this.v1));
        }
    }

    /**
     * Receives the vertices of a rendered model part and keeps the sides that face the front (north) as upright
     * rectangles; sides turned or tilted otherwise are left out.
     */
    private static final class FrontCollector implements VertexConsumer {
        private final List<Quad> quads = new ArrayList<>();
        private final float[][] corners = new float[QUAD_CORNERS][];
        private int count;

        /**
         * Takes one whole vertex, the way model cubes write them, and checks a side after its fourth one.
         *
         * @param x       position from the entity's right to its left, so from left to right for the viewer
         * @param y       position downwards
         * @param z       position away from the viewer
         * @param red     unused
         * @param green   unused
         * @param blue    unused
         * @param alpha   unused
         * @param u       texture u
         * @param v       texture v
         * @param overlay unused
         * @param light   unused
         * @param normalX unused
         * @param normalY unused
         * @param normalZ direction of the side, -1 for the front
         */
        @Override
        public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v,
                           int overlay, int light, float normalX, float normalY, float normalZ) {
            this.corners[this.count++] = new float[]{x, y, z, u, v};

            if (this.count < QUAD_CORNERS)
                return;

            this.count = 0;

            if (normalZ < FRONT_NORMAL)
                addSide();
        }

        /**
         * Keeps the side of the last four vertices if it is an upright rectangle.
         */
        private void addSide() {
            float[] topLeft = this.corners[0];
            float[] bottomRight = this.corners[0];

            for (float[] corner : this.corners) {
                if (corner[0] + corner[1] < topLeft[0] + topLeft[1])
                    topLeft = corner;

                if (corner[0] + corner[1] > bottomRight[0] + bottomRight[1])
                    bottomRight = corner;
            }

            for (float[] corner : this.corners) {
                if (!isOnEdge(corner[0], topLeft[0], bottomRight[0]) || !isOnEdge(corner[1], topLeft[1], bottomRight[1]))
                    return;
            }

            this.quads.add(new Quad(topLeft[0], topLeft[1], bottomRight[0], bottomRight[1], topLeft[2],
                    topLeft[3], topLeft[4], bottomRight[3], bottomRight[4]));
        }

        /**
         * Tells whether a coordinate lies on one of two edges.
         *
         * @param value  the coordinate
         * @param first  one edge
         * @param second the other edge
         * @return {@code true} if it does
         */
        private static boolean isOnEdge(float value, float first, float second) {
            return Math.abs(value - first) < EPSILON || Math.abs(value - second) < EPSILON;
        }

        /**
         * Not used by model cubes, which write whole vertices.
         *
         * @param x unused
         * @param y unused
         * @param z unused
         * @return this consumer
         */
        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        /**
         * Ignores the color.
         *
         * @param red   unused
         * @param green unused
         * @param blue  unused
         * @param alpha unused
         * @return this consumer
         */
        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            return this;
        }

        /**
         * Not used by model cubes, which write whole vertices.
         *
         * @param u unused
         * @param v unused
         * @return this consumer
         */
        @Override
        public VertexConsumer uv(float u, float v) {
            return this;
        }

        /**
         * Ignores the overlay.
         *
         * @param u unused
         * @param v unused
         * @return this consumer
         */
        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        /**
         * Ignores the light.
         *
         * @param u unused
         * @param v unused
         * @return this consumer
         */
        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        /**
         * Not used by model cubes, which write whole vertices.
         *
         * @param x unused
         * @param y unused
         * @param z unused
         * @return this consumer
         */
        @Override
        public VertexConsumer normal(float x, float y, float z) {
            return this;
        }

        /**
         * Not used by model cubes, which write whole vertices.
         */
        @Override
        public void endVertex() {
        }

        /**
         * Ignores the default color.
         *
         * @param red   unused
         * @param green unused
         * @param blue  unused
         * @param alpha unused
         */
        @Override
        public void defaultColor(int red, int green, int blue, int alpha) {
        }

        /**
         * Ignores the default color.
         */
        @Override
        public void unsetDefaultColor() {
        }
    }
}
