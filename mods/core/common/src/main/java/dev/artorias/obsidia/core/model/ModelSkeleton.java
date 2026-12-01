package dev.artorias.obsidia.core.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bone hierarchy of a Blockbench model read from its {@code .geo.json}: names, parents, pivots and rest rotations,
 * without cubes. Everything is kept in Blockbench's own coordinates (model pixels, front towards -Z), the frame the
 * renderer draws the model in: the exporter mirrors X and the X and Y rotations, which the loader turns back exactly
 * like the renderer does. Bones are ordered so every parent comes before its children.
 */
public final class ModelSkeleton {
    private final String[] names;
    private final int[] parents;
    private final float[] pivots;
    private final float[] rotations;
    private final Map<String, Integer> indices;

    /**
     * Creates the skeleton from bones already ordered parents first.
     *
     * @param names     bone names
     * @param parents   index of each bone's parent, -1 for a root bone
     * @param pivots    pivot of each bone, three values per bone, in model pixels
     * @param rotations rest rotation of each bone around X, Y and Z, three values per bone, in radians
     */
    private ModelSkeleton(String[] names, int[] parents, float[] pivots, float[] rotations) {
        this.names = names;
        this.parents = parents;
        this.pivots = pivots;
        this.rotations = rotations;
        this.indices = new HashMap<>();

        for (int i = 0; i < names.length; i++) {
            this.indices.put(names[i], i);
        }
    }

    /**
     * Reads the bones of a model.
     *
     * @param location model file below the assets of its mod, e.g. {@code obsidia_siege:geo/entity/ballista.geo.json}
     * @return the skeleton of the first geometry in the file
     * @throws IllegalStateException when the file is missing, has no geometry or a bone names a missing parent
     */
    public static ModelSkeleton load(ResourceLocation location) {
        JsonArray geometries = ModelResources.readAsset(location).getAsJsonArray("minecraft:geometry");

        if (geometries == null || geometries.isEmpty())
            throw new IllegalStateException("Model " + location + " has no geometry");

        JsonArray bones = geometries.get(0).getAsJsonObject().getAsJsonArray("bones");
        Map<String, JsonObject> byName = new HashMap<>();
        List<String> order = new ArrayList<>();

        for (JsonElement element : bones) {
            JsonObject bone = element.getAsJsonObject();

            byName.put(bone.get("name").getAsString(), bone);
        }

        for (JsonElement element : bones) {
            addParentsFirst(element.getAsJsonObject().get("name").getAsString(), byName, order, location);
        }

        int count = order.size();
        String[] names = order.toArray(new String[0]);
        int[] parents = new int[count];
        float[] pivots = new float[count * 3];
        float[] rotations = new float[count * 3];

        for (int i = 0; i < count; i++) {
            JsonObject bone = byName.get(names[i]);
            float[] pivot = readVector(bone, "pivot");
            float[] rotation = readVector(bone, "rotation");

            parents[i] = bone.has("parent") ? order.indexOf(bone.get("parent").getAsString()) : -1;
            pivots[i * 3] = -pivot[0];
            pivots[i * 3 + 1] = pivot[1];
            pivots[i * 3 + 2] = pivot[2];
            rotations[i * 3] = -rotation[0] * Mth.DEG_TO_RAD;
            rotations[i * 3 + 1] = -rotation[1] * Mth.DEG_TO_RAD;
            rotations[i * 3 + 2] = rotation[2] * Mth.DEG_TO_RAD;
        }

        return new ModelSkeleton(names, parents, pivots, rotations);
    }

    /**
     * Adds a bone to the order after all of its ancestors.
     *
     * @param name     bone to add
     * @param byName   every bone of the model by name
     * @param order    bones added so far, parents first
     * @param location model file, for error messages
     */
    private static void addParentsFirst(String name, Map<String, JsonObject> byName, List<String> order, ResourceLocation location) {
        if (order.contains(name))
            return;

        JsonObject bone = byName.get(name);

        if (bone == null)
            throw new IllegalStateException("Model " + location + " has no bone " + name);

        if (bone.has("parent"))
            addParentsFirst(bone.get("parent").getAsString(), byName, order, location);

        order.add(name);
    }

    /**
     * Reads a three-component vector of a bone.
     *
     * @param bone bone object of the model file
     * @param key  name of the vector
     * @return the vector, zero when the bone has none
     */
    private static float[] readVector(JsonObject bone, String key) {
        JsonArray array = bone.getAsJsonArray(key);

        if (array == null)
            return new float[3];

        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    /**
     * Returns the number of bones.
     *
     * @return number of bones of the model
     */
    public int size() {
        return this.names.length;
    }

    /**
     * Finds a bone by name.
     *
     * @param name bone name
     * @return index of the bone, or -1 when the model has no such bone
     */
    public int indexOf(String name) {
        Integer index = this.indices.get(name);

        return index == null ? -1 : index;
    }

    /**
     * Returns the name of a bone.
     *
     * @param bone index of the bone
     * @return name of the bone
     */
    public String name(int bone) {
        return this.names[bone];
    }

    /**
     * Returns the parent of a bone.
     *
     * @param bone index of the bone
     * @return index of the parent, always lower than the bone's own, or -1 for a root bone
     */
    public int parent(int bone) {
        return this.parents[bone];
    }

    /**
     * Returns one coordinate of a bone's pivot.
     *
     * @param bone index of the bone
     * @param axis 0 for X, 1 for Y, 2 for Z
     * @return the coordinate, in model pixels
     */
    public float pivot(int bone, int axis) {
        return this.pivots[bone * 3 + axis];
    }

    /**
     * Returns one angle of a bone's rest rotation.
     *
     * @param bone index of the bone
     * @param axis 0 for X, 1 for Y, 2 for Z
     * @return the angle, in radians
     */
    public float restRotation(int bone, int axis) {
        return this.rotations[bone * 3 + axis];
    }
}
