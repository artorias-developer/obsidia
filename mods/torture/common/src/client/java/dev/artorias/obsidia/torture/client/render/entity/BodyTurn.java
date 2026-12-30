package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * One turn of a rope or a strap around a prisoner as its model is posed in this frame and around what it is tied to: the
 * convex outline of the parts cut at the height of the turn, closed around the points added besides. Straight pieces lie
 * between its corners, each as long as its outer edge, so the outer corners meet exactly. Used by one layer after the other
 * on the render thread: {@link #start}, then {@link #cut} and {@link #add}, then {@link #draw}; nothing is allocated.
 */
final class BodyTurn {
    private static final float THICKER = 0.025F;
    private static final int MAX_POINTS = 512;
    private static final int[][] EDGES = {{0, 1}, {2, 3}, {4, 5}, {6, 7}, {0, 2}, {1, 3}, {4, 6}, {5, 7}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static final float[] XS = new float[MAX_POINTS];
    private static final float[] ZS = new float[MAX_POINTS];
    private static final int[] ORDER = new int[MAX_POINTS];
    private static final int[] HULL = new int[MAX_POINTS + 1];
    private static final Vector3f[] CORNERS = {new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(), new Vector3f(),
            new Vector3f(), new Vector3f()};
    private static final Quaternionf TURN = new Quaternionf();
    private static final int MAX_DEPTH = 8;
    private static final Matrix4f[] MATRICES = new Matrix4f[MAX_DEPTH + 1];

    static {
        for (int i = 0; i < MATRICES.length; i++) {
            MATRICES[i] = new Matrix4f();
        }
    }

    private static int count;
    private static int corners;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private BodyTurn() {
    }

    /**
     * Starts a turn with the points of the body, the arms and the crossed arms of a prisoner at a height.
     *
     * @param parts  parts of the prisoner
     * @param height height of the middle of the turn, in model pixels with y pointing down
     * @return {@code false} if no part reaches the height
     */
    static boolean start(PrisonerParts parts, float height) {
        count = 0;
        cut(parts.body(), height);
        cut(parts.rightArm(), height);
        cut(parts.leftArm(), height);
        cut(parts.crossedArms(), height);
        return count > 0;
    }

    /**
     * Starts a turn with the points of the body, the legs and the arms of a lying prisoner at a height. Arms that are pulled
     * out of the turn leave it smoothly: their points move into the body.
     *
     * @param parts  parts of the prisoner, with a body
     * @param height height of the middle of the turn, in model pixels with y pointing down
     * @param free   how far the arms are out of the turn, 0 to 1
     */
    static void startLying(PrisonerParts parts, float height, float free) {
        count = 0;
        cut(parts.body(), height);
        cut(parts.rightLeg(), height);
        cut(parts.leftLeg(), height);
        cut(parts.rightHindLeg(), height);
        cut(parts.leftHindLeg(), height);

        int arms = count;

        if (free >= 1.0F)
            return;

        cut(parts.rightArm(), height);
        cut(parts.leftArm(), height);

        for (int i = arms; i < count; i++) {
            XS[i] = Mth.lerp(free, XS[i], parts.body().x);
            ZS[i] = Mth.lerp(free, ZS[i], parts.body().z);
        }
    }

    /**
     * Adds the points where the cubes of a part and of its children cross a height to the points of the turn. The pose
     * of the part goes into the matrix of its depth; children deeper than {@link #MAX_DEPTH} are left out.
     *
     * @param part  the part
     * @param y     the height
     */
    private static void cut(@Nullable ModelPart part, float y) {
        if (part != null)
            cut(0, part, y);
    }

    /**
     * Adds where the edges of a part's cubes and of its children cross a height to the points of the turn.
     *
     * @param depth how deep in the tree of parts the part is, {@code 0} for a part of the model
     * @param part  the part
     * @param y     the height, in model pixels with y pointing down
     */
    private static void cut(int depth, ModelPart part, float y) {
        if (!part.visible || depth == MAX_DEPTH)
            return;

        Matrix4f matrix = pose(depth == 0 ? MATRICES[1].identity() : MATRICES[depth + 1].set(MATRICES[depth]), part);
        ModelPartAccessor accessor = (ModelPartAccessor) (Object) part;

        for (ModelPart.Cube cube : accessor.obsidia$getCubes()) {
            corners(cube, matrix);

            for (int[] edge : EDGES) {
                Vector3f from = CORNERS[edge[0]];
                Vector3f to = CORNERS[edge[1]];

                if ((from.y - y) * (to.y - y) > 0.0F || from.y == to.y)
                    continue;

                float share = (y - from.y) / (to.y - from.y);

                add(from.x + (to.x - from.x) * share, from.z + (to.z - from.z) * share);
            }
        }

        for (ModelPart child : accessor.obsidia$getChildren().values()) {
            cut(depth + 1, child, y);
        }
    }

    /**
     * Moves a pose to the pivot of a part and turns and scales it like vanilla does before drawing the part.
     *
     * @param matrix pose of the parent, in model pixels, changed
     * @param part   the part
     * @return the matrix
     */
    private static Matrix4f pose(Matrix4f matrix, ModelPart part) {
        return matrix.translate(part.x, part.y, part.z).rotateZYX(part.zRot, part.yRot, part.xRot).scale(part.xScale, part.yScale, part.zScale);
    }

    /**
     * Puts the eight corners of a cube, moved by a pose, into {@link #CORNERS}, numbered by their bits: x, y, z.
     *
     * @param cube   the cube
     * @param matrix the pose
     */
    private static void corners(ModelPart.Cube cube, Matrix4f matrix) {
        for (int i = 0; i < CORNERS.length; i++) {
            CORNERS[i].set((i & 1) == 0 ? cube.minX : cube.maxX, (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ);
            matrix.transformPosition(CORNERS[i]);
        }
    }

    /**
     * Adds a point to the points of the turn, while there is room.
     *
     * @param x X in model pixels
     * @param z Z in model pixels
     */
    static void add(float x, float z) {
        if (count == MAX_POINTS)
            return;

        XS[count] = x;
        ZS[count] = z;
        count++;
    }

    /**
     * Finds the convex outline of the points of the turn (Andrew's monotone chain) into {@link #HULL}, counterclockwise
     * seen with x to the right and z down, without points on its edges, and counts its corners into {@link #corners}.
     */
    private static void hull() {
        for (int i = 0; i < count; i++) {
            ORDER[i] = i;
        }

        for (int i = 1; i < count; i++) {
            int point = ORDER[i];
            int j = i - 1;

            while (j >= 0 && (XS[ORDER[j]] > XS[point] || XS[ORDER[j]] == XS[point] && ZS[ORDER[j]] > ZS[point])) {
                ORDER[j + 1] = ORDER[j];
                j--;
            }

            ORDER[j + 1] = point;
        }

        int size = 0;

        for (int i = 0; i < count; i++) {
            while (size >= 2 && cross(HULL[size - 2], HULL[size - 1], ORDER[i]) <= 0.0F) {
                size--;
            }

            HULL[size++] = ORDER[i];
        }

        int lower = size + 1;

        for (int i = count - 2; i >= 0; i--) {
            while (size >= lower && cross(HULL[size - 2], HULL[size - 1], ORDER[i]) <= 0.0F) {
                size--;
            }

            HULL[size++] = ORDER[i];
        }

        corners = size - 1;
    }

    /**
     * Returns the cross product of the way from the first point to the second and from the first to the third,
     * positive for a left turn.
     *
     * @param first  index of the first point
     * @param second index of the second point
     * @param third  index of the third point
     * @return the cross product
     */
    private static float cross(int first, int second, int third) {
        return (XS[second] - XS[first]) * (ZS[third] - ZS[first]) - (ZS[second] - ZS[first]) * (XS[third] - XS[first]);
    }

    /**
     * Draws the turn around the outline: along every edge, moved out of it by a distance, a straight rope or strap from
     * the corner of the outer edges with the edge before to the corner with the edge after, in pieces of about
     * their length. Every other edge is {@link #THICKER} thicker on each side (the last of an odd number twice as
     * much), so where two edges overlap at a corner their faces never lie in one plane and do not flicker.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param piece     piece of rope or strap, along x
     * @param length    length of the piece
     * @param thickness how thick it is outwards
     * @param y         height of the middle of the turn
     * @param gap       how far clothes and armor stand out of the parts
     */
    static void draw(PoseStack poseStack, VertexConsumer buffer, int light, Part piece, float length, float thickness, float y, float gap) {
        hull();

        if (corners < 3)
            return;

        float out = gap + thickness / 2.0F;
        float edge = gap + thickness;

        for (int i = 0; i < corners; i++) {
            int before = HULL[(i + corners - 1) % corners];
            int corner = HULL[i];
            int next = HULL[(i + 1) % corners];
            int after = HULL[(i + 2) % corners];
            float dx = XS[next] - XS[corner];
            float dz = ZS[next] - ZS[corner];
            float side = Mth.sqrt(dx * dx + dz * dz);

            if (side <= 0.0F)
                continue;

            dx /= side;
            dz /= side;

            float startTurn = turn(XS[corner] - XS[before], ZS[corner] - ZS[before], dx, dz);
            float endTurn = turn(dx, dz, XS[after] - XS[next], ZS[after] - ZS[next]);
            float start = -edge * (float) Math.tan(startTurn / 2.0F);
            float end = side + edge * (float) Math.tan(endTurn / 2.0F);
            float x0 = XS[corner] + dz * out;
            float z0 = ZS[corner] - dx * out;
            int pieces = Math.max(1, Mth.ceil((end - start) / length));
            float step = (end - start) / pieces;
            float angle = (float) Math.atan2(-dz, dx);
            int size = corners % 2 == 1 && i == corners - 1 ? 2 : i % 2;
            float thick = 1.0F + 2.0F * THICKER * size / thickness;

            TURN.rotationY(angle);

            for (int index = 0; index < pieces; index++) {
                float along = start + step * (index + 0.5F);

                poseStack.pushPose();
                poseStack.translate(x0 + dx * along, y, z0 + dz * along);
                poseStack.mulPose(TURN);
                poseStack.scale(step / length, thick, thick);
                piece.draw(poseStack.last(), buffer, light, OverlayTexture.NO_OVERLAY);
                poseStack.popPose();
            }
        }
    }

    /**
     * Draws the turn as one closed strap: the pieces are cut off along the bisector of every corner, so two edges share
     * their end points on every side and nothing lies over or beside the other, no slit opens and nothing flickers. The
     * texture runs on in its own size along every edge.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param piece     piece of strap along x, its middle at the pivot, without ends
     * @param length    length of the piece
     * @param thickness how thick it is outwards
     * @param y         height of the middle of the turn
     * @param gap       how far clothes and armor stand out of the parts
     */
    static void drawClosed(PoseStack poseStack, VertexConsumer buffer, int light, Part piece, float length, float thickness, float y, float gap) {
        hull();

        if (corners < 3)
            return;

        for (int i = 0; i < corners; i++) {
            int before = HULL[(i + corners - 1) % corners];
            int corner = HULL[i];
            int next = HULL[(i + 1) % corners];
            int after = HULL[(i + 2) % corners];
            float dx = XS[next] - XS[corner];
            float dz = ZS[next] - ZS[corner];
            float side = Mth.sqrt(dx * dx + dz * dz);

            if (side <= 0.0F)
                continue;

            dx /= side;
            dz /= side;

            float startCut = (float) Math.tan(turn(XS[corner] - XS[before], ZS[corner] - ZS[before], dx, dz) / 2.0F);
            float endCut = (float) Math.tan(turn(dx, dz, XS[after] - XS[next], ZS[after] - ZS[next]) / 2.0F);
            float whole = side + (gap + thickness) * (startCut + endCut);
            int pieces = Math.max(1, Mth.ceil(whole / length));

            for (int index = 0; index < pieces; index++) {
                float from = index * length / whole;
                float share = Math.min(1.0F, whole / length - index);
                float to = index == pieces - 1 ? 1.0F : (index + 1) * length / whole;

                drawCut(poseStack.last(), buffer, light, piece.vertices(), share, from, to, side, startCut, endCut, corner, dx, dz, y,
                        gap + thickness / 2.0F);
            }
        }
    }

    /**
     * Draws one piece of a closed strap, bent into the shape between the cuts of its edge.
     *
     * @param pose     pose in model pixels
     * @param buffer   vertex buffer
     * @param light    packed light
     * @param values   vertices of the piece ({@link Part})
     * @param share    share of the piece that is left before the end of the edge
     * @param from     where the piece starts, as a share of the edge
     * @param to       where it ends
     * @param side     length of the edge of the outline
     * @param startCut how much longer the edge gets at its start per pixel outwards
     * @param endCut   the same at its end
     * @param corner   index of the point the edge starts at
     * @param dx       X of the direction of the edge
     * @param dz       Z of the direction of the edge
     * @param y        height of the middle of the strap
     * @param middle   how far the middle of the strap lies out of the outline
     */
    private static void drawCut(PoseStack.Pose pose, VertexConsumer buffer, int light, float[] values, float share, float from, float to,
                                float side, float startCut, float endCut, int corner, float dx, float dz, float y, float middle) {
        int face = 4 * Part.VERTEX_SIZE;

        for (int first = 0; first < values.length; first += face) {
            float leftU = values[first + 3];

            for (int index = first; index < first + face; index += Part.VERTEX_SIZE) {
                if (values[index] < 0.0F)
                    leftU = values[index + 3];
            }

            for (int index = first; index < first + face; index += Part.VERTEX_SIZE) {
                boolean right = values[index] > 0.0F;
                float out = middle - values[index + 2];
                float along = Mth.lerp(right ? to : from, -out * startCut, side + out * endCut);
                float u = right ? Mth.lerp(share, leftU, values[index + 3]) : leftU;
                float normalX = values[index + 5];
                float normalZ = values[index + 7];

                buffer.vertex(pose.pose(), XS[corner] + dx * along + dz * out, y + values[index + 1], ZS[corner] + dz * along - dx * out)
                        .color(1.0F, 1.0F, 1.0F, 1.0F)
                        .uv(u, values[index + 4])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(pose.normal(), dx * normalX - dz * normalZ, values[index + 6], dz * normalX + dx * normalZ)
                        .endVertex();
            }
        }
    }

    /**
     * Draws something on the front or the back of the turn drawn last, in its middle: a buckle. Uses the outline found
     * for that turn.
     *
     * @param poseStack pose stack in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param piece     the part, its front at negative z
     * @param y         height of the middle of the turn
     * @param out       how far the pivot of the part lies out of the outline
     * @param back      whether it goes on the back
     */
    static void drawBuckle(PoseStack poseStack, VertexConsumer buffer, int light, Part piece, float y, float out, boolean back) {
        for (int i = 0; i < corners; i++) {
            float x = XS[HULL[i]];
            float dx = XS[HULL[(i + 1) % corners]] - x;

            if (back ? x <= 0.0F || x + dx > 0.0F : x > 0.0F || x + dx <= 0.0F)
                continue;

            float z = ZS[HULL[i]];
            float dz = ZS[HULL[(i + 1) % corners]] - z;
            float side = Mth.sqrt(dx * dx + dz * dz);

            poseStack.pushPose();
            poseStack.translate(dz / side * out, y, z - dz * x / dx - dx / side * out);
            poseStack.mulPose(TURN.rotationY((float) Math.atan2(-dz, dx)));
            piece.draw(poseStack.last(), buffer, light, OverlayTexture.NO_OVERLAY);
            poseStack.popPose();
            return;
        }
    }

    /**
     * Returns the angle a way turns by from one direction to the next.
     *
     * @param ax X of the first direction
     * @param az Z of the first direction
     * @param bx X of the next direction
     * @param bz Z of the next direction
     * @return the turn, 0 to pi, in radians
     */
    private static float turn(float ax, float az, float bx, float bz) {
        return Math.abs((float) Math.atan2(ax * bz - az * bx, ax * bx + az * bz));
    }
}
