package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Parts of a model the poses of held prisoners move ({@link PilloryPose}, {@link GuillotinePose},
 * {@link GallowsPose}); those the model lacks
 * are {@code null}. Humanoid models and hierarchical ones with vanilla's part names (villagers, illagers, witches) have
 * them; four-legged hierarchical ones with vanilla's names (the creeper: head, body, front and hind legs, no arms) give
 * their front legs as the legs and their hind legs besides ({@link #isFourLegged}). Also keeps the scale the renderer
 * gives the model of the held entity drawn now.
 *
 * @param head         the head
 * @param body         the body
 * @param rightArm     the right arm
 * @param leftArm      the left arm
 * @param rightLeg     the right leg, the right front leg of a four-legged model
 * @param leftLeg      the left leg, the left front leg of a four-legged model
 * @param rightHindLeg the right hind leg of a four-legged model
 * @param leftHindLeg  the left hind leg of a four-legged model
 * @param crossedArms  crossed arms of villagers and illagers
 */
public record PrisonerParts(@Nullable ModelPart head, @Nullable ModelPart body, @Nullable ModelPart rightArm, @Nullable ModelPart leftArm,
                            @Nullable ModelPart rightLeg, @Nullable ModelPart leftLeg, @Nullable ModelPart rightHindLeg,
                            @Nullable ModelPart leftHindLeg, @Nullable ModelPart crossedArms) {
    private static float scale = 1.0F;

    /**
     * Returns how much the pose stack enlarges upright lengths, to measure the scale a renderer gives its model.
     *
     * @param poseStack the pose stack
     * @return the scale
     */
    public static float measure(PoseStack poseStack) {
        Matrix4f pose = poseStack.last().pose();

        return Mth.sqrt(pose.m10() * pose.m10() + pose.m11() * pose.m11() + pose.m12() * pose.m12());
    }

    /**
     * Notes the scale of the held entity drawn next, also used by the layers of its renderer.
     *
     * @param drawn size of a model pixel in world pixels
     */
    public static void setScale(float drawn) {
        scale = drawn;
    }

    /**
     * Returns the scale of the held entity drawn now.
     *
     * @return size of a model pixel in world pixels
     */
    public static float getScale() {
        return scale;
    }

    /**
     * Takes the parts out of a model.
     *
     * @param model the model
     * @return the parts, or {@code null} for a model of another build
     */
    public static @Nullable PrisonerParts of(EntityModel<?> model) {
        if (model instanceof HumanoidModel<?> humanoid)
            return new PrisonerParts(humanoid.head, humanoid.body, humanoid.rightArm, humanoid.leftArm, humanoid.rightLeg, humanoid.leftLeg, null, null, null);

        if (!(model instanceof HierarchicalModel<?> hierarchical))
            return null;

        Map<String, ModelPart> children = ((ModelPartAccessor) (Object) hierarchical.root()).obsidia$getChildren();

        if (!children.containsKey("body"))
            return null;

        if (children.containsKey("right_front_leg") && children.containsKey("right_hind_leg"))
            return new PrisonerParts(children.get("head"), children.get("body"), null, null, children.get("right_front_leg"),
                    children.get("left_front_leg"), children.get("right_hind_leg"), children.get("left_hind_leg"), null);

        if (!children.containsKey("right_leg"))
            return null;

        return new PrisonerParts(children.get("head"), children.get("body"), children.get("right_arm"), children.get("left_arm"),
                children.get("right_leg"), children.get("left_leg"), null, null, children.get("arms"));
    }

    /**
     * Tells whether the model stands on four legs, like a creeper's.
     *
     * @return {@code true} if it has hind legs
     */
    public boolean isFourLegged() {
        return this.rightHindLeg != null;
    }

    /**
     * Returns the least Z of the own cubes of a part, from its pivot.
     *
     * @param part the part
     * @return the front of its cubes in model pixels, 0 for a part without cubes
     */
    public static float front(ModelPart part) {
        List<ModelPart.Cube> cubes = ((ModelPartAccessor) (Object) part).obsidia$getCubes();
        float front = cubes.isEmpty() ? 0.0F : Float.MAX_VALUE;

        for (ModelPart.Cube cube : cubes) {
            front = Math.min(front, cube.minZ);
        }

        return front;
    }

    /**
     * Returns the greatest Z of the own cubes of a part, from its pivot.
     *
     * @param part the part
     * @return the back of its cubes in model pixels, 0 for a part without cubes
     */
    public static float back(ModelPart part) {
        List<ModelPart.Cube> cubes = ((ModelPartAccessor) (Object) part).obsidia$getCubes();
        float back = cubes.isEmpty() ? 0.0F : -Float.MAX_VALUE;

        for (ModelPart.Cube cube : cubes) {
            back = Math.max(back, cube.maxZ);
        }

        return back;
    }

    /**
     * Gives every part its rest pose: vanilla sets only some of their positions again for the next entity.
     */
    public void resetPose() {
        for (ModelPart part : new ModelPart[]{this.head, this.body, this.rightArm, this.leftArm, this.rightLeg, this.leftLeg, this.rightHindLeg,
                this.leftHindLeg, this.crossedArms}) {
            if (part != null)
                part.resetPose();
        }
    }

    /**
     * Lets the hat and the outer layer of a player's skin follow the parts they cover, as vanilla does after posing.
     *
     * @param model the model
     */
    public static void copyToOuterParts(EntityModel<?> model) {
        if (model instanceof HumanoidModel<?> humanoid)
            humanoid.hat.copyFrom(humanoid.head);

        if (!(model instanceof PlayerModel<?> player))
            return;

        player.jacket.copyFrom(player.body);
        player.rightSleeve.copyFrom(player.rightArm);
        player.leftSleeve.copyFrom(player.leftArm);
        player.rightPants.copyFrom(player.rightLeg);
        player.leftPants.copyFrom(player.leftLeg);
    }

    /**
     * Wraps an angle to half a turn either way: this version passes the turn of the head to the model unwrapped.
     *
     * @param angle the angle, in radians
     * @return the same direction between minus and plus half a turn
     */
    public static float wrap(float angle) {
        return Mth.wrapDegrees(angle * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
    }
}
