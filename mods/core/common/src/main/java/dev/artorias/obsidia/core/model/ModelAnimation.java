package dev.artorias.obsidia.core.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.SharedConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * One Blockbench animation read from an {@code .animation.json}: the rotation and position keyframes of its bones,
 * sampled with linear interpolation, the only interpolation the Obsidia models use. Scale keyframes are left out:
 * they only stretch ropes and change no part's place. Values are converted into the model's own frame like the
 * renderer does (see {@link ModelSkeleton}). Bones the model does not have are skipped.
 */
public final class ModelAnimation {

    private final float lengthTicks;
    private final Channel[] rotations;
    private final Channel[] positions;

    /**
     * Creates the animation.
     *
     * @param lengthTicks length of the animation, in ticks
     * @param rotations   rotation keyframes per bone index, null for bones without them
     * @param positions   position keyframes per bone index, null for bones without them
     */
    private ModelAnimation(float lengthTicks, Channel[] rotations, Channel[] positions) {
        this.lengthTicks = lengthTicks;
        this.rotations = rotations;
        this.positions = positions;
    }

    /**
     * Reads every animation of an animation file.
     *
     * @param location animation file below the assets of its mod, e.g.
     *                 {@code obsidia_siege:animations/entity/ballista.animation.json}
     * @param skeleton bones of the animated model
     * @return the animations by name, e.g. {@code animation.ballista.reload}
     * @throws IllegalStateException when the file is missing or a keyframe is not a number
     */
    public static Map<String, ModelAnimation> load(ResourceLocation location, ModelSkeleton skeleton) {
        JsonObject animations = ModelResources.readAsset(location).getAsJsonObject("animations");
        Map<String, ModelAnimation> result = new HashMap<>();

        if (animations == null)
            return result;

        for (Map.Entry<String, JsonElement> entry : animations.entrySet()) {
            JsonObject animation = entry.getValue().getAsJsonObject();
            JsonObject bones = animation.getAsJsonObject("bones");
            Channel[] rotations = new Channel[skeleton.size()];
            Channel[] positions = new Channel[skeleton.size()];
            float length = animation.has("animation_length") ? animation.get("animation_length").getAsFloat() * SharedConstants.TICKS_PER_SECOND : 0.0F;

            if (bones != null) {
                for (Map.Entry<String, JsonElement> bone : bones.entrySet()) {
                    int index = skeleton.indexOf(bone.getKey());
                    JsonObject channels = bone.getValue().getAsJsonObject();

                    if (index < 0)
                        continue;

                    rotations[index] = readChannel(channels.get("rotation"), true, location);
                    positions[index] = readChannel(channels.get("position"), false, location);
                    length = Math.max(length, Math.max(lastTime(rotations[index]), lastTime(positions[index])));
                }
            }

            result.put(entry.getKey(), new ModelAnimation(length, rotations, positions));
        }

        return result;
    }

    /**
     * Returns the time of the last keyframe of a channel.
     *
     * @param channel channel, may be null
     * @return the time of its last keyframe in ticks, 0 for a missing channel
     */
    private static float lastTime(Channel channel) {
        return channel == null ? 0.0F : channel.times[channel.times.length - 1];
    }

    /**
     * Reads the keyframes of one channel, converted into the model's frame: rotations to radians with X and Y
     * mirrored, positions with X mirrored.
     *
     * @param json     the channel: a constant vector or keyframes by time in seconds, or null
     * @param rotation whether the channel is a rotation
     * @param location animation file, for error messages
     * @return the channel, or null when there is none
     */
    private static Channel readChannel(JsonElement json, boolean rotation, ResourceLocation location) {
        if (json == null)
            return null;

        TreeMap<Float, float[]> keyframes = new TreeMap<>();

        if (json.isJsonObject()) {
            for (Map.Entry<String, JsonElement> keyframe : json.getAsJsonObject().entrySet()) {
                keyframes.put(Float.parseFloat(keyframe.getKey()) * SharedConstants.TICKS_PER_SECOND, readValue(keyframe.getValue(), location));
            }
        } else {
            keyframes.put(0.0F, readValue(json, location));
        }

        List<Float> times = new ArrayList<>(keyframes.keySet());
        float[] timeArray = new float[times.size()];
        float[] values = new float[times.size() * 3];
        float sign = rotation ? Mth.DEG_TO_RAD : 1.0F;

        for (int i = 0; i < timeArray.length; i++) {
            float[] value = keyframes.get(times.get(i));

            timeArray[i] = times.get(i);
            values[i * 3] = -value[0] * sign;
            values[i * 3 + 1] = rotation ? -value[1] * sign : value[1];
            values[i * 3 + 2] = value[2] * sign;
        }

        return new Channel(timeArray, values);
    }

    /**
     * Reads the vector of one keyframe.
     *
     * @param json     the keyframe: a vector, a single number, or an object with {@code vector}, {@code post} or
     *                 {@code pre}
     * @param location animation file, for error messages
     * @return the three components
     */
    private static float[] readValue(JsonElement json, ResourceLocation location) {
        if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            JsonElement value = object.has("vector") ? object.get("vector") : object.has("post") ? object.get("post") : object.get("pre");

            if (value == null)
                throw new IllegalStateException("Keyframe without a value in " + location);

            return readValue(value, location);
        }

        if (json.isJsonArray()) {
            JsonArray array = json.getAsJsonArray();

            return new float[]{readNumber(array.get(0), location), readNumber(array.get(1), location), readNumber(array.get(2), location)};
        }

        float value = readNumber(json, location);

        return new float[]{value, value, value};
    }

    /**
     * Reads one keyframe component.
     *
     * @param json     the component, a number or a string holding one
     * @param location animation file, for error messages
     * @return the number
     */
    private static float readNumber(JsonElement json, ResourceLocation location) {
        try {
            return json.getAsJsonPrimitive().isNumber() ? json.getAsFloat() : Float.parseFloat(json.getAsString().trim());
        } catch (NumberFormatException | IllegalStateException exception) {
            throw new IllegalStateException("Keyframe value " + json + " in " + location + " is not a number", exception);
        }
    }

    /**
     * Returns the length of the animation.
     *
     * @return the length, in ticks
     */
    public float lengthTicks() {
        return this.lengthTicks;
    }

    /**
     * Adds the animation at a moment to a pose, on top of what the pose already holds.
     *
     * @param pose pose of the same model
     * @param tick moment of the animation in ticks; before the first keyframe the first one applies, after the last
     *             one the last
     */
    public void apply(ModelPose pose, float tick) {
        for (int bone = 0; bone < this.rotations.length; bone++) {
            Channel rotation = this.rotations[bone];
            Channel position = this.positions[bone];

            if (rotation != null)
                pose.rotate(bone, rotation.sample(tick, 0), rotation.sample(tick, 1), rotation.sample(tick, 2));

            if (position != null)
                pose.move(bone, position.sample(tick, 0), position.sample(tick, 1), position.sample(tick, 2));
        }
    }

    /**
     * Keyframes of one bone channel.
     *
     * @param times  keyframe times in ticks, ascending
     * @param values three values per keyframe
     */
    private record Channel(float[] times, float[] values) {
        /**
         * Interpolates one component linearly between the keyframes around a moment.
         *
         * @param tick moment in ticks
         * @param axis component, 0 to 2
         * @return the interpolated value
         */
        private float sample(float tick, int axis) {
            int last = this.times.length - 1;

            if (tick <= this.times[0])
                return this.values[axis];

            if (tick >= this.times[last])
                return this.values[last * 3 + axis];

            int next = 1;

            while (this.times[next] < tick) {
                next++;
            }

            float start = this.times[next - 1];
            float delta = (tick - start) / (this.times[next] - start);

            return Mth.lerp(delta, this.values[(next - 1) * 3 + axis], this.values[next * 3 + axis]);
        }
    }
}
