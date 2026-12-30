package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import mod.azure.azurelib.cache.object.GeoCube;
import mod.azure.azurelib.cache.object.GeoQuad;
import mod.azure.azurelib.cache.object.GeoVertex;
import mod.azure.azurelib.model.AzBakedModel;
import mod.azure.azurelib.model.AzBone;

import java.util.ArrayList;
import java.util.List;

/**
 * One bone of a Blockbench model drawn on a vanilla entity model: its faces around the pivot of the bone, in model
 * pixels with y pointing down like in vanilla's models. The bone's cubes must not be turned. The faces are kept as plain
 * numbers, so drawing them walks one array.
 *
 * @param vertices position (x, y, z), texture position (u, v) and normal (x, y, z) of every vertex, four per face
 */
record Part(float[] vertices) {
    /**
     * Number of values of a vertex.
     */
    static final int VERTEX_SIZE = 8;

    /**
     * Takes a bone out of a baked model. The model has y pointing up and the entity's right at positive x, vanilla's
     * models both the other way round, which is half a turn around z, so the faces keep their winding.
     *
     * @param model the baked model
     * @param name  name of the bone
     * @return the part, empty if the model has no such bone (a resource pack replaced it)
     */
    static Part of(AzBakedModel model, String name) {
        AzBone bone = model.getBoneOrNull(name);

        if (bone == null)
            return new Part(new float[0]);

        float pixels = (float) ModelUnits.PIXELS_PER_BLOCK;
        List<GeoQuad> quads = new ArrayList<>();

        for (GeoCube cube : bone.getCubes()) {
            for (GeoQuad quad : cube.quads()) {
                if (quad != null)
                    quads.add(quad);
            }
        }

        float[] vertices = new float[quads.size() * 4 * VERTEX_SIZE];
        int index = 0;

        for (GeoQuad quad : quads) {
            for (GeoVertex vertex : quad.vertices()) {
                vertices[index++] = bone.getPivotX() - vertex.position().x() * pixels;
                vertices[index++] = bone.getPivotY() - vertex.position().y() * pixels;
                vertices[index++] = vertex.position().z() * pixels - bone.getPivotZ();
                vertices[index++] = vertex.texU();
                vertices[index++] = vertex.texV();
                vertices[index++] = -quad.normal().x();
                vertices[index++] = -quad.normal().y();
                vertices[index++] = quad.normal().z();
            }
        }

        return new Part(vertices);
    }

    /**
     * Draws the part.
     *
     * @param pose    pose of the pivot, in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     */
    void draw(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay) {
        float[] values = this.vertices;

        for (int index = 0; index < values.length; index += VERTEX_SIZE) {
            buffer.vertex(pose.pose(), values[index], values[index + 1], values[index + 2])
                    .color(1.0F, 1.0F, 1.0F, 1.0F)
                    .uv(values[index + 3], values[index + 4])
                    .overlayCoords(overlay)
                    .uv2(light)
                    .normal(pose.normal(), values[index + 5], values[index + 6], values[index + 7])
                    .endVertex();
        }
    }
}
