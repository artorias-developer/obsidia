package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.core.client.mixin.ModelPartAccessor;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartNames;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;

/**
 * Parts of a model the poses of held prisoners move ({@link PilloryPose}, {@link GuillotinePose},
 * {@link GallowsPose}, {@link BurningStakePose}, {@link IronMaidenPose}); those the model lacks
 * are {@code null}. Humanoid models and hierarchical ones with vanilla's part names (villagers, illagers, witches) have
 * them; four-legged hierarchical ones with vanilla's names (the creeper: head, body, front and hind legs, no arms) give
 * their front legs as the legs and their hind legs besides ({@link #isFourLegged}). Also keeps the scale the renderer
 * gives the model of the held entity drawn now. The parts are taken out of a model once and kept while the model lives (a
 * resource reload makes new renderers and models).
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
    /**
     * How far down, in blocks, vanilla's living entity renderer moves a model so that its feet stand on the entity's
     * position.
     */
    public static final float MODEL_ORIGIN = 1.501F;
    private static final PrisonerParts NONE = new PrisonerParts(null, null, null, null, null, null, null, null, null);
    private static final Map<EntityModel<?>, PrisonerParts> CACHE = new WeakHashMap<>();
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
     * Returns the parts of a model, taken out of it once per model ({@link #find}): the poses ask for them several times a
     * frame for every held prisoner.
     *
     * @param model the model
     * @return the parts, or {@code null} for a model of another build
     */
    public static @Nullable PrisonerParts of(EntityModel<?> model) {
        PrisonerParts parts = CACHE.computeIfAbsent(model, PrisonerParts::find);

        return parts == NONE ? null : parts;
    }

    /**
     * Tells whether the prisoner a block holds is drawn with the rope or the straps of the block around it: it is visible
     * and its model has a body to wind them around. Otherwise the block goes on showing its own.
     *
     * @param prison the block
     * @return {@code true} if somebody held there wears them
     */
    public static boolean isBound(PrisonBlockEntity prison) {
        PrisonSeatEntity seat = prison.getSeat();

        if (seat == null || !prison.isOccupied() || !(seat.getFirstPassenger() instanceof LivingEntity prisoner) || prisoner.isInvisible()
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(prisoner) instanceof LivingEntityRenderer<?, ?> renderer))
            return false;

        PrisonerParts parts = of(renderer.getModel());

        return parts != null && parts.body() != null;
    }

    /**
     * Takes the parts out of a model.
     *
     * @param model the model
     * @return the parts, or {@link #NONE} for a model of another build
     */
    private static PrisonerParts find(EntityModel<?> model) {
        if (model instanceof HumanoidModel<?> humanoid)
            return new PrisonerParts(humanoid.head, humanoid.body, humanoid.rightArm, humanoid.leftArm, humanoid.rightLeg, humanoid.leftLeg, null, null, null);

        if (!(model instanceof HierarchicalModel<?> hierarchical))
            return NONE;

        Map<String, ModelPart> children = ((ModelPartAccessor) (Object) hierarchical.root()).obsidia$getChildren();

        if (!children.containsKey(PartNames.BODY))
            return NONE;

        if (children.containsKey(PartNames.RIGHT_FRONT_LEG) && children.containsKey(PartNames.RIGHT_HIND_LEG))
            return new PrisonerParts(children.get(PartNames.HEAD), children.get(PartNames.BODY), null, null, children.get(PartNames.RIGHT_FRONT_LEG),
                    children.get(PartNames.LEFT_FRONT_LEG), children.get(PartNames.RIGHT_HIND_LEG), children.get(PartNames.LEFT_HIND_LEG), null);

        if (!children.containsKey(PartNames.RIGHT_LEG))
            return NONE;

        return new PrisonerParts(children.get(PartNames.HEAD), children.get(PartNames.BODY), children.get(PartNames.RIGHT_ARM),
                children.get(PartNames.LEFT_ARM), children.get(PartNames.RIGHT_LEG), children.get(PartNames.LEFT_LEG), null, null,
                children.get(PartNames.ARMS));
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
        resetPose(this.head);
        resetPose(this.body);
        resetPose(this.rightArm);
        resetPose(this.leftArm);
        resetPose(this.rightLeg);
        resetPose(this.leftLeg);
        resetPose(this.rightHindLeg);
        resetPose(this.leftHindLeg);
        resetPose(this.crossedArms);
    }

    /**
     * Gives every part its rest pose, the head turned as vanilla turned it.
     */
    public void stand() {
        float headX = this.head == null ? 0.0F : this.head.xRot;
        float headY = this.head == null ? 0.0F : this.head.yRot;

        resetPose();

        if (this.head != null) {
            this.head.xRot = headX;
            this.head.yRot = headY;
        }
    }

    /**
     * Gives a part its rest pose.
     *
     * @param part the part, or {@code null} if the model lacks it
     */
    private static void resetPose(@Nullable ModelPart part) {
        if (part != null)
            part.resetPose();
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
