package dev.artorias.obsidia.core.client.render;

import dev.artorias.obsidia.core.client.mixin.AgeableListModelAccessor;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.core.api.ModelUnits;
import net.minecraft.client.model.AgeableListModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Finds the legs of a humanoid model by their shape, so something can be drawn on them (the ropes of a bola, shackles)
 * and their step can be cut ({@link #restrain}). Humanoid
 * models differ ({@code HumanoidModel} for players, zombies, skeletons, piglins and endermen, {@code IllagerModel},
 * {@code VillagerModel} for villagers and witches), so the legs are not taken from one model class: a leg is a part,
 * not turned in the rest pose and not under a turned part, that reaches down to the lowest point of the model
 * ({@link #GROUND_TOLERANCE}) and is at least {@link #MIN_HEIGHT} tall and about as tall as it is wide
 * ({@link #MIN_TALLNESS}); a player's trouser layers count too. The parts are taken from
 * {@link HierarchicalModel#root()} or the body parts of an {@link AgeableListModel} (never the head); other models have
 * no known legs. The legs are worked out once per model from its rest pose and kept ({@link #of}), so a frame only
 * reads the current part positions.
 */
public final class EntityLegs {
    /**
     * How far above the lowest point of the model a leg may end, in model pixels.
     */
    public static final float GROUND_TOLERANCE = 0.5F;
    /**
     * Shortest leg, in model pixels.
     */
    public static final float MIN_HEIGHT = 2.0F;
    /**
     * Smallest ratio of a leg's height to its widest side.
     */
    public static final float MIN_TALLNESS = 0.8F;
    /**
     * Share of the vanilla step a bound leg keeps: the legs still move, a little.
     */
    public static final float STEP_SHARE = 0.3F;

    /**
     * How far boots stand out of a leg, in model pixels.
     */
    public static final float BOOTS_GAP = 1.0F;
    /**
     * How far leggings stand out of a leg, in model pixels.
     */
    public static final float LEGGINGS_GAP = 0.5F;

    private static final float PIXEL = (float) (1.0 / ModelUnits.PIXELS_PER_BLOCK);
    private static final Map<EntityModel<?>, List<Leg>> LEGS = new WeakHashMap<>();

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private EntityLegs() {
    }

    /**
     * A leg part with the parts above it, whose current offsets add up to its place.
     *
     * @param part      the leg part
     * @param ancestors the parts above it, from the top
     */
    public record Leg(ModelPart part, List<ModelPart> ancestors) {
        /**
         * Current x of the leg's pivot in model space.
         *
         * @return x in model pixels
         */
        public float x() {
            float x = this.part.x;

            for (ModelPart ancestor : this.ancestors) {
                x += ancestor.x;
            }

            return x;
        }

        /**
         * Current y of the leg's pivot in model space.
         *
         * @return y in model pixels
         */
        public float y() {
            float y = this.part.y;

            for (ModelPart ancestor : this.ancestors) {
                y += ancestor.y;
            }

            return y;
        }

        /**
         * Current z of the leg's pivot in model space.
         *
         * @return z in model pixels
         */
        public float z() {
            float z = this.part.z;

            for (ModelPart ancestor : this.ancestors) {
                z += ancestor.z;
            }

            return z;
        }
    }

    /**
     * Returns the legs of a model, worked out on the first call and kept while the model exists.
     *
     * @param model the model
     * @return its legs, empty when the model has none that can be found
     */
    public static List<Leg> of(EntityModel<?> model) {
        return LEGS.computeIfAbsent(model, EntityLegs::find);
    }

    /**
     * Returns how far something around a lower leg has to stay off it, so armor does not cover it.
     *
     * @param entity the entity
     * @return {@link #BOOTS_GAP} with drawn boots (armor, no other item in their slot), {@link #LEGGINGS_GAP} with leggings only, otherwise 0
     */
    public static float armorGap(LivingEntity entity) {
        if (entity.getItemBySlot(EquipmentSlot.FEET).getItem() instanceof ArmorItem)
            return BOOTS_GAP;

        return entity.getItemBySlot(EquipmentSlot.LEGS).isEmpty() ? 0.0F : LEGGINGS_GAP;
    }

    /**
     * Turns the pose of a render layer into the space of the legs, in model pixels: the body of a baby of an
     * {@link AgeableListModel} is scaled and moved like the model does it.
     *
     * @param poseStack pose stack in the model space of the renderer, pushed by the caller
     * @param model     the model
     */
    public static void applyBodyPose(PoseStack poseStack, EntityModel<?> model) {
        if (model instanceof AgeableListModel<?> ageable && model.young) {
            AgeableListModelAccessor baby = (AgeableListModelAccessor) ageable;
            float scale = 1.0F / baby.obsidia$getBabyBodyScale();

            poseStack.scale(scale, scale, scale);
            poseStack.translate(0.0F, baby.obsidia$getBodyYOffset() * PIXEL, 0.0F);
        }

        poseStack.scale(PIXEL, PIXEL, PIXEL);
    }

    /**
     * Cuts the step of bound legs to {@link #STEP_SHARE} of the vanilla one, after the model was posed for a frame: every
     * rotation keeps only that share of its turn away from the rest pose. The pace needs no change: vanilla drives the
     * walk by the distance moved, so a slowed entity already steps as much slower as the slowdown of the settings, and
     * not at all when it cannot move. The position stays, so a crouching humanoid keeps its legs where vanilla moved
     * them.
     *
     * @param legs the legs
     */
    public static void restrain(List<Leg> legs) {
        for (Leg leg : legs) {
            PartPose rest = leg.part().getInitialPose();
            ModelPart part = leg.part();

            part.xRot = rest.xRot + (part.xRot - rest.xRot) * STEP_SHARE;
            part.yRot = rest.yRot + (part.yRot - rest.yRot) * STEP_SHARE;
            part.zRot = rest.zRot + (part.zRot - rest.zRot) * STEP_SHARE;
        }
    }

    /**
     * Works out the legs of a model from its rest pose.
     *
     * @param model the model
     * @return its legs, empty for a model whose parts cannot be reached or that has no leg
     */
    private static List<Leg> find(EntityModel<?> model) {
        List<Candidate> parts = new ArrayList<>();

        if (model instanceof HierarchicalModel<?> hierarchical)
            collect(hierarchical.root(), List.of(), 0.0F, 0.0F, 0.0F, parts);
        else if (model instanceof AgeableListModel<?> ageable) {
            for (ModelPart part : ((AgeableListModelAccessor) ageable).obsidia$bodyParts()) {
                collect(part, List.of(), 0.0F, 0.0F, 0.0F, parts);
            }
        }

        float lowest = -Float.MAX_VALUE;

        for (Candidate candidate : parts) {
            lowest = Math.max(lowest, candidate.bottom);
        }

        List<Leg> legs = new ArrayList<>();

        for (Candidate candidate : parts) {
            if (candidate.bottom >= lowest - GROUND_TOLERANCE && candidate.height >= MIN_HEIGHT && candidate.height >= candidate.widest * MIN_TALLNESS)
                legs.add(candidate.leg);
        }

        return List.copyOf(legs);
    }

    /**
     * Collects a part and the parts below it with their rest place in model space; a part turned in its rest pose and
     * everything below it is left out, since its cubes do not stand upright.
     *
     * @param part      the part
     * @param ancestors the parts above it, from the top
     * @param x         rest x of the parent's pivot in model space
     * @param y         rest y of the parent's pivot in model space
     * @param z         rest z of the parent's pivot in model space
     * @param out       list the measured parts are added to
     */
    private static void collect(ModelPart part, List<ModelPart> ancestors, float x, float y, float z, List<Candidate> out) {
        PartPose rest = part.getInitialPose();

        if (rest.xRot != 0.0F || rest.yRot != 0.0F || rest.zRot != 0.0F)
            return;

        float px = x + rest.x;
        float py = y + rest.y;
        float pz = z + rest.z;
        ModelPartAccessor access = (ModelPartAccessor) (Object) part;
        List<ModelPart.Cube> cubes = access.obsidia$getCubes();

        if (!cubes.isEmpty()) {
            float top = Float.MAX_VALUE;
            float bottom = -Float.MAX_VALUE;
            float width = 0.0F;
            float depth = 0.0F;

            for (ModelPart.Cube cube : cubes) {
                top = Math.min(top, py + cube.minY);
                bottom = Math.max(bottom, py + cube.maxY);
                width = Math.max(width, cube.maxX - cube.minX);
                depth = Math.max(depth, cube.maxZ - cube.minZ);
            }

            out.add(new Candidate(new Leg(part, ancestors), bottom, bottom - top, Math.max(width, depth)));
        }

        List<ModelPart> below = new ArrayList<>(ancestors);

        below.add(part);

        for (ModelPart child : access.obsidia$getChildren().values()) {
            collect(child, List.copyOf(below), px, py, pz, out);
        }
    }

    /**
     * A measured part of the rest pose.
     *
     * @param leg    the part with its ancestors
     * @param bottom lowest point of its cubes in model space (y points down)
     * @param height height of its cubes
     * @param widest widest side of its cubes
     */
    private record Candidate(Leg leg, float bottom, float height, float widest) {
    }
}
