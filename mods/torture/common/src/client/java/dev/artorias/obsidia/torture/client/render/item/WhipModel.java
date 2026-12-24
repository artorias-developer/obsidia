package dev.artorias.obsidia.torture.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.ModelUnits;
import mod.azure.azurelib.common.cache.object.GeoCube;
import mod.azure.azurelib.common.cache.object.GeoQuad;
import mod.azure.azurelib.common.cache.object.GeoVertex;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.AzBone;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Faces of the whip model as plain numbers, so drawing it walks two arrays. The model lies straight along -Z with the
 * middle of the fist at the origin.
 *
 * @param source baked model the faces were taken from
 * @param handle vertices of the grip, four per face
 * @param lash   vertices of all pieces of the lash, four per face
 * @param cuts   for every vertex of the lash the cut between two pieces it lies on, counted from the hand
 */
record WhipModel(AzBakedModel source, float[] handle, float[] lash, int[] cuts) {
    private static final int VERTEX_SIZE = 8;
    private static final String HANDLE_BONE = "handle";
    private static final Vector3f POINT = new Vector3f();
    private static final Vector3f NORMAL = new Vector3f();

    /**
     * Takes the whip out of a baked model. Bones missing in a replaced model are left out.
     *
     * @param model the baked model
     * @return the whip
     */
    static WhipModel of(AzBakedModel model) {
        List<AzBone> pieces = new ArrayList<>();

        for (int index = 1; index <= WhipRenderer.SEGMENTS; index++) {
            addBone(model, WhipRenderer.LASH_BONE_PREFIX + index, pieces);
        }

        List<AzBone> grip = new ArrayList<>();

        addBone(model, HANDLE_BONE, grip);

        float[] lash = vertices(pieces);
        int[] cuts = new int[lash.length / VERTEX_SIZE];

        for (int index = 0; index < cuts.length; index++) {
            float distance = -lash[index * VERTEX_SIZE + 2] - WhipRenderer.LASH_START;

            cuts[index] = Mth.clamp(Math.round(distance / WhipRenderer.SEGMENT_LENGTH), 0, WhipRenderer.SEGMENTS);
        }

        return new WhipModel(model, vertices(grip), lash, cuts);
    }

    /**
     * Adds a bone of the model to a list, if the model has it.
     *
     * @param model the baked model
     * @param name  name of the bone
     * @param bones the list
     */
    private static void addBone(AzBakedModel model, String name, List<AzBone> bones) {
        AzBone bone = model.getBoneOrNull(name);

        if (bone != null)
            bones.add(bone);
    }

    /**
     * Copies the faces of bones: position in model pixels, texture position and normal of every vertex.
     *
     * @param bones the bones
     * @return the numbers of their vertices
     */
    private static float[] vertices(List<AzBone> bones) {
        float pixels = (float) ModelUnits.PIXELS_PER_BLOCK;
        List<GeoQuad> quads = new ArrayList<>();

        for (AzBone bone : bones) {
            for (GeoCube cube : bone.getCubes()) {
                for (GeoQuad quad : cube.quads()) {
                    if (quad != null)
                        quads.add(quad);
                }
            }
        }

        float[] vertices = new float[quads.size() * 4 * VERTEX_SIZE];
        int index = 0;

        for (GeoQuad quad : quads) {
            for (GeoVertex vertex : quad.vertices()) {
                vertices[index++] = vertex.position().x() * pixels;
                vertices[index++] = vertex.position().y() * pixels;
                vertices[index++] = vertex.position().z() * pixels;
                vertices[index++] = vertex.texU();
                vertices[index++] = vertex.texV();
                vertices[index++] = quad.normal().x();
                vertices[index++] = quad.normal().y();
                vertices[index++] = quad.normal().z();
            }
        }

        return vertices;
    }

    /**
     * Draws the grip and the bent lash. Every vertex of the lash is moved with the cut it lies on.
     *
     * @param pose      pose of the fist, the grip along -Z, in model pixels
     * @param buffer    vertex buffer
     * @param light     packed light
     * @param overlay   packed overlay
     * @param positions middle of every cut
     * @param turns     turn of every cut
     */
    void draw(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, Vector3f[] positions, Quaternionf[] turns) {
        float[] values = this.handle;

        for (int index = 0; index < values.length; index += VERTEX_SIZE) {
            POINT.set(values[index], values[index + 1], values[index + 2]);
            NORMAL.set(values[index + 5], values[index + 6], values[index + 7]);
            put(pose, buffer, light, overlay, values[index + 3], values[index + 4]);
        }

        values = this.lash;

        for (int vertex = 0; vertex < this.cuts.length; vertex++) {
            int index = vertex * VERTEX_SIZE;
            int cut = this.cuts[vertex];

            turns[cut].transform(POINT.set(values[index], values[index + 1], 0.0F)).add(positions[cut]);
            turns[cut].transform(NORMAL.set(values[index + 5], values[index + 6], values[index + 7]));
            put(pose, buffer, light, overlay, values[index + 3], values[index + 4]);
        }
    }

    /**
     * Writes the vertex at {@link #POINT} with the normal {@link #NORMAL}, scratch vectors of the render thread.
     *
     * @param pose    pose of the fist, in model pixels
     * @param buffer  vertex buffer
     * @param light   packed light
     * @param overlay packed overlay
     * @param u       horizontal texture position
     * @param v       vertical texture position
     */
    private static void put(PoseStack.Pose pose, VertexConsumer buffer, int light, int overlay, float u, float v) {
        buffer.addVertex(pose, POINT.x, POINT.y, POINT.z)
                .setColor(-1)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, NORMAL.x, NORMAL.y, NORMAL.z);
    }
}
