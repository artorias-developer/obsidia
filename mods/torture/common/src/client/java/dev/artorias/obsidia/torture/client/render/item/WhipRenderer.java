package dev.artorias.obsidia.torture.client.render.item;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.artorias.obsidia.core.api.Easing;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.core.model.ModelAnimation;
import dev.artorias.obsidia.core.model.ModelPose;
import dev.artorias.obsidia.core.model.ModelSkeleton;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import mod.azure.azurelib.common.model.AzBakedModel;
import mod.azure.azurelib.common.model.cache.AzBakedModelCache;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Draws the whip in the hand of an entity, in first and third person, instead of its flat icon: the Blockbench model
 * {@link #MODEL} posed by its animation {@value #SWING_ANIMATION}. The animation is held at its start while the arm is
 * still and follows the swing of the arm, which vanilla already sends to every client, so nothing is synced and every
 * player sees the same.
 * <p>
 * The animation moves the lash relative to the body, not to the arm: the turn of the arm is undone for it, so the lash
 * hangs down while the arm swings in walking and flies straight at the target while vanilla's attack pulls the arm
 * aside. Its first pieces lead over from the direction of the grip. The bone {@code arm} of the animation raises the arm
 * and twists the body for the windup and the blow, in place of vanilla's attack. Angles are in radians, lengths in model pixels.
 */
public final class WhipRenderer {
    /**
     * Model of the whip.
     */
    public static final ResourceLocation MODEL = ObsidiaTorture.REGISTRAR.id("geo/entity/whip.geo.json");
    /**
     * Texture of the whip.
     */
    public static final ResourceLocation TEXTURE = ObsidiaTorture.REGISTRAR.id("textures/entity/whip.png");
    /**
     * Name of the animation of a swing; its first and last frames are the whip at rest.
     */
    public static final String SWING_ANIMATION = "animation.whip.swing";
    /**
     * Distance from the middle of the fist to the start of the lash.
     */
    public static final float LASH_START = 8.0F;
    /**
     * Number of pieces of the lash, the bones {@code lash_1} and on.
     */
    public static final int SEGMENTS = 18;
    /**
     * Length of one piece of the lash at rest, as in the model.
     */
    public static final float SEGMENT_LENGTH = 3.0F;
    /**
     * Length of one piece of the lash stretched by the blow: the tip then is 6 blocks in front of a player, as far as the
     * whip hits ({@code WhipItem.EXTRA_REACH}).
     */
    public static final float STRETCHED_SEGMENT_LENGTH = 5.4F;
    /**
     * Start of the names of the bones of the lash, followed by the number of the piece from 1.
     */
    public static final String LASH_BONE_PREFIX = "lash_";

    private static final String ARM_BONE_NAME = "arm";
    private static final ResourceLocation ANIMATIONS = ObsidiaTorture.REGISTRAR.id("animations/entity/whip.animation.json");
    private static final float LASH_SINK = 0.5F;
    private static final int EASED_SEGMENTS = 3;
    private static final float ARM_REST_PITCH = -Mth.PI / 10.0F;
    private static final float SHOULDER_DISTANCE = 5.0F;
    private static final float ARM_LENGTH = 10.0F;
    private static final float REST_GRIP_HEIGHT = gripHeight(ARM_REST_PITCH);
    private static final float MAX_GRIP_LIFT = 8.0F;
    private static final float TAIL_DISTANCE = 30.0F;
    private static final float GRIP_PITCH = 50.0F * Mth.DEG_TO_RAD;
    private static final float GRIP_YAW = 10.0F * Mth.DEG_TO_RAD;
    private static final float SWING_GRIP_YAW = 14.0F * Mth.DEG_TO_RAD;
    private static final float SWING_GRIP_PITCH = 10.0F * Mth.DEG_TO_RAD;
    private static final float SWING_GRIP_SHARE = 0.85F;
    private static final float AIM_YAW = 4.0F * Mth.DEG_TO_RAD;
    private static final float AIM_PITCH = 8.5F * Mth.DEG_TO_RAD;
    private static final float FIRST_PERSON_SCALE = 0.6F;
    private static final float FIRST_PERSON_HEIGHT = 0.2F;
    private static final float GRIP_DROP_PIXELS = 2.0F;
    private static final float GRIP_FORWARD_PIXELS = 1.0F;
    private static final float ARM_RAISE_START = 0.0F;
    private static final float ARM_RAISE_END = 0.1F;
    private static final float ARM_LOWER_START = 0.85F;
    private static final float ARM_LOWER_END = 1.0F;
    private static final float GRIP_FLATTEN_START = 0.24F;
    private static final float GRIP_FLATTEN_END = 0.38F;
    private static final float STRETCH_START = 0.2F;
    private static final float STRETCH_FULL = 0.42F;
    private static final float STRETCH_BACK_START = 0.54F;
    private static final float STRETCH_BACK_END = 0.72F;
    private static final float AIM_START = 0.16F;
    private static final float AIM_FULL = 0.34F;
    private static final float AIM_BACK_START = 0.6F;
    private static final float AIM_BACK_END = 0.9F;
    private static final float STRIKE_START = 0.0F;
    private static final float STRIKE_FULL = 0.1F;
    private static final float STRIKE_BACK_START = 0.62F;
    private static final float STRIKE_BACK_END = 0.95F;
    private static final float VANILLA_SWING_YAW = 45.0F;
    private static final float VANILLA_SWING_YAW_BACK = 20.0F;
    private static final float VANILLA_SWING_ROLL = 20.0F;
    private static final float VANILLA_SWING_PITCH = 80.0F;
    private static final float LIFT_START = Mth.PI / 3.0F;
    private static final float LIFT_END = Mth.PI;
    private static final float HAND_SIDE_SWING = 0.4F;
    private static final float HAND_SIDE_LIFT = 0.05F;
    private static final float HAND_SIDE_AIM = 0.2F;
    private static final float HAND_UP_SWING = 0.2F;
    private static final float HAND_UP_LIFT = 0.32F;
    private static final float HAND_UP_AIM = 0.1F;
    private static final float HAND_FORWARD_SWING = 0.2F;
    private static final float HAND_FORWARD_LIFT = 0.1F;
    private static final float HAND_FORWARD_AIM = 0.3F;

    private static final ModelSkeleton SKELETON = ModelSkeleton.load(MODEL);
    private static final ModelAnimation SWING = ModelAnimation.load(ANIMATIONS, SKELETON).get(SWING_ANIMATION);
    private static final ModelPose POSE = new ModelPose(SKELETON);
    private static final int[] BONES = new int[SEGMENTS];
    private static final int ARM_BONE = SKELETON.indexOf(ARM_BONE_NAME);
    private static final Quaternionf NO_TURN = new Quaternionf();
    private static final Quaternionf LASH = new Quaternionf();
    private static final Quaternionf GRIP = new Quaternionf();
    private static final Quaternionf ARM = new Quaternionf();
    private static final Quaternionf SWING_GRIP = new Quaternionf();
    private static final Vector3f STEP = new Vector3f();
    private static final Vector3f[] POSITIONS = new Vector3f[SEGMENTS + 1];
    private static final Quaternionf[] TURNS = new Quaternionf[SEGMENTS + 1];
    @Nullable
    private static WhipModel model;

    static {
        for (int index = 0; index < SEGMENTS; index++) {
            BONES[index] = SKELETON.indexOf(LASH_BONE_PREFIX + (index + 1));
        }

        for (int index = 0; index <= SEGMENTS; index++) {
            POSITIONS[index] = new Vector3f();
            TURNS[index] = new Quaternionf();
        }
    }

    /**
     * Prevents instantiation; the class only holds the drawing.
     */
    private WhipRenderer() {
    }

    /**
     * Loads the class, which reads the bones and the animation of the whip. Called once by the client initializer, so
     * the files are not read when the first whip is drawn.
     */
    public static void init() {
    }

    /**
     * Poses the arms and the body of a model swinging the whip, in place of vanilla's attack animation: the arm goes
     * back over the shoulder and strikes forward, the body twists with it. At both ends of the swing it blends with the
     * pose the model already has.
     *
     * @param model the model, already posed for walking and holding
     * @param arm   arm that swings the whip
     * @param swing progress of the swing
     */
    public static void poseArms(HumanoidModel<?> model, HumanoidArm arm, float swing) {
        sample(swing);

        boolean left = arm == HumanoidArm.LEFT;
        ModelPart part = left ? model.leftArm : model.rightArm;
        float twist = ARM_BONE < 0 ? 0.0F : POSE.rotation(ARM_BONE, 1) * (left ? 1.0F : -1.0F);
        float share = smooth(ARM_RAISE_START, ARM_RAISE_END, swing) * (1.0F - smooth(ARM_LOWER_START, ARM_LOWER_END, swing));

        model.body.yRot = twist;
        model.rightArm.z = Mth.sin(twist) * SHOULDER_DISTANCE;
        model.rightArm.x = -Mth.cos(twist) * SHOULDER_DISTANCE;
        model.leftArm.z = -Mth.sin(twist) * SHOULDER_DISTANCE;
        model.leftArm.x = Mth.cos(twist) * SHOULDER_DISTANCE;
        model.rightArm.yRot += twist;
        model.leftArm.yRot += twist;
        part.xRot = Mth.lerp(share, part.xRot, -armRaise());
    }

    /**
     * Puts the animation at a moment of the swing into {@link #POSE}.
     *
     * @param swing progress of the swing
     */
    private static void sample(float swing) {
        POSE.reset();
        SWING.apply(POSE, swing * SWING.lengthTicks());
    }

    /**
     * Reads from the sampled animation how far the arm is raised.
     *
     * @return the angle from hanging down
     */
    private static float armRaise() {
        return ARM_BONE < 0 ? -ARM_REST_PITCH : POSE.rotation(ARM_BONE, 0);
    }

    /**
     * Draws the whip in the hand of an entity model.
     *
     * @param entity       entity holding the whip
     * @param stack        the whip
     * @param arm          arm holding it
     * @param armPart      the arm in the model, or {@code null} if the model has no humanoid arms
     * @param poseStack    pose stack in the space of the held item, in blocks
     * @param bufferSource render buffers
     * @param light        packed light
     * @return {@code false} if the model is missing, so the flat icon is drawn
     */
    public static boolean renderThirdPerson(LivingEntity entity, ItemStack stack, HumanoidArm arm, @Nullable ModelPart armPart,
                                            PoseStack poseStack, MultiBufferSource bufferSource, int light) {
        WhipModel whip = currentModel();

        if (whip == null)
            return false;

        float partialTick = partialTick(entity);
        float swing = swingOf(entity, arm, partialTick);
        float aim = aimShare(swing);
        float pitch = -entity.getViewXRot(partialTick) * Mth.DEG_TO_RAD * aim;
        float pixel = 1.0F / (float) ModelUnits.PIXELS_PER_BLOCK;

        if (armPart == null)
            LASH.rotationX(ARM_REST_PITCH + pitch);
        else
            LASH.rotationX(armPart.xRot).rotateY(armPart.yRot).rotateZ(-armPart.zRot).rotateX(pitch + tailPitch(armPart.xRot) * (1.0F - strikeShare(swing)));

        sample(swing);
        poseStack.pushPose();
        poseStack.translate(0.0F, -GRIP_DROP_PIXELS * pixel, GRIP_FORWARD_PIXELS * pixel);
        poseStack.mulPose(GRIP.rotationX(Mth.HALF_PI));
        draw(whip, swing, arm, pixel, stack, poseStack, bufferSource, light);
        poseStack.popPose();
        return true;
    }

    /**
     * Finds how far the lash at rest has to turn up or down, so its tail stays on the ground while the swing of the arm in
     * walking lifts and lowers the grip.
     *
     * @param armPitch pitch of the arm
     * @return the angle, 0 for a still arm
     */
    private static float tailPitch(float armPitch) {
        return Mth.clamp(gripHeight(armPitch) - REST_GRIP_HEIGHT, -MAX_GRIP_LIFT, MAX_GRIP_LIFT) / TAIL_DISTANCE;
    }

    /**
     * Measures the height of the end of the grip from the shoulder.
     *
     * @param armPitch pitch of the arm
     * @return the height, negative below the shoulder
     */
    private static float gripHeight(float armPitch) {
        return -ARM_LENGTH * Mth.cos(armPitch) - LASH_START * Mth.sin(armPitch);
    }

    /**
     * Draws the whip in the own hand in first person. Vanilla's attack moves and tips the whole hand aside, which
     * is undone: during the swing the hand goes up and back over the shoulder and strikes where the player looks, the grip
     * turning as the arm of the animation does; at rest the lash hangs down
     * in the world however far the player looks up or down.
     *
     * @param entity       the player
     * @param stack        the whip
     * @param arm          arm holding it
     * @param poseStack    pose stack in the space of the held item, in blocks
     * @param bufferSource render buffers
     * @param light        packed light
     * @return {@code false} if the model is missing, so the flat icon is drawn
     */
    public static boolean renderFirstPerson(LivingEntity entity, ItemStack stack, HumanoidArm arm, PoseStack poseStack,
                                            MultiBufferSource bufferSource, int light) {
        WhipModel whip = currentModel();

        if (whip == null)
            return false;

        float partialTick = partialTick(entity);
        float swing = swingOf(entity, arm, partialTick);
        float side = arm == HumanoidArm.LEFT ? -1.0F : 1.0F;
        float aim = aimShare(swing);

        float strike = strikeShare(swing);

        sample(swing);
        GRIP.rotationY(side * GRIP_YAW).rotateX(GRIP_PITCH);
        undoFirstPersonSwing(swing, side);
        SWING_GRIP.set(ARM).rotateY(side * SWING_GRIP_YAW).rotateX(Math.max((armRaise() - GRIP_PITCH) * SWING_GRIP_SHARE,
                Mth.lerp(smooth(GRIP_FLATTEN_START, GRIP_FLATTEN_END, swing), GRIP_PITCH, SWING_GRIP_PITCH)));
        GRIP.slerp(SWING_GRIP, strike);
        LASH.set(GRIP).conjugate().mul(ARM).rotateY(side * AIM_YAW * aim)
                .rotateX(AIM_PITCH * aim + entity.getViewXRot(partialTick) * Mth.DEG_TO_RAD * (1.0F - aim));

        moveHand(swing, strike, aim, side);

        poseStack.pushPose();
        poseStack.translate(STEP.x, STEP.y + FIRST_PERSON_HEIGHT, STEP.z);
        poseStack.mulPose(GRIP);
        draw(whip, swing, arm, FIRST_PERSON_SCALE / (float) ModelUnits.PIXELS_PER_BLOCK, stack, poseStack, bufferSource, light);
        poseStack.popPose();
        return true;
    }

    /**
     * Puts into {@link #ARM} the inverse of the turn vanilla gives an item swung in first person
     * ({@code ItemInHandRenderer.applyItemArmAttackTransform}).
     *
     * @param swing progress of the swing
     * @param side  1 for the right hand, -1 for the left one
     */
    private static void undoFirstPersonSwing(float swing, float side) {
        float turn = Mth.sin(swing * swing * Mth.PI);
        float tip = Mth.sin(Mth.sqrt(swing) * Mth.PI);

        ARM.rotationY(side * (VANILLA_SWING_YAW - VANILLA_SWING_YAW_BACK * turn) * Mth.DEG_TO_RAD)
                .rotateZ(side * -VANILLA_SWING_ROLL * tip * Mth.DEG_TO_RAD)
                .rotateX(-VANILLA_SWING_PITCH * tip * Mth.DEG_TO_RAD)
                .rotateY(side * -VANILLA_SWING_YAW * Mth.DEG_TO_RAD)
                .conjugate();
    }

    /**
     * Puts into {@link #STEP} how far the hand moves in first person, in blocks in the space of the held item: vanilla's
     * movement ({@code ItemInHandRenderer.renderArmWithItem}) is taken back, the hand rises with the arm of the animation
     * and reaches forward in the blow.
     *
     * @param swing  progress of the swing
     * @param strike share of the own movement over vanilla's
     * @param aim    how much the whip is thrown forward, 0 to 1
     * @param side   1 for the right hand, -1 for the left one
     */
    private static void moveHand(float swing, float strike, float aim, float side) {
        float root = Mth.sqrt(swing) * Mth.PI;
        float lift = smooth(LIFT_START, LIFT_END, armRaise());

        STEP.set(side * (HAND_SIDE_SWING * Mth.sin(root) + HAND_SIDE_LIFT * lift - HAND_SIDE_AIM * aim),
                -HAND_UP_SWING * Mth.sin(root * 2.0F) + HAND_UP_LIFT * lift + HAND_UP_AIM * aim,
                HAND_FORWARD_SWING * Mth.sin(swing * Mth.PI) + HAND_FORWARD_LIFT * lift - HAND_FORWARD_AIM * aim).mul(strike);
        ARM.transform(STEP);
    }

    /**
     * Poses the lash from the sampled animation and draws the whip.
     *
     * @param whip         the model
     * @param swing        progress of the swing
     * @param arm          arm holding the whip
     * @param pixel        size of a model pixel, in blocks
     * @param stack        the whip
     * @param poseStack    pose stack in the fist, the grip along -Z
     * @param bufferSource render buffers
     * @param light        packed light
     */
    private static void draw(WhipModel whip, float swing, HumanoidArm arm, float pixel, ItemStack stack, PoseStack poseStack,
                             MultiBufferSource bufferSource, int light) {
        VertexConsumer buffer = ItemRenderer.getFoilBufferDirect(bufferSource, RenderType.entityCutout(TEXTURE), false, stack.hasFoil());

        poseLash(swing, arm == HumanoidArm.LEFT);
        poseStack.scale(pixel, pixel, pixel);
        whip.draw(poseStack.last(), buffer, light, OverlayTexture.NO_OVERLAY, POSITIONS, TURNS);
    }

    /**
     * Places the ends of the pieces of the lash into the scratch arrays of the render thread: every piece points where
     * the animation turns its bone, seen from the body ({@link #LASH}), and starts where the one before ends. The cut
     * between two pieces is turned halfway between them, so both share it and the joint has no gap. The blow
     * stretches the pieces.
     *
     * @param swing  progress of the swing
     * @param mirror whether the whip is in the left hand, which mirrors the turns to the side
     */
    private static void poseLash(float swing, boolean mirror) {
        float length = Mth.lerp(smooth(STRETCH_START, STRETCH_FULL, swing) * (1.0F - smooth(STRETCH_BACK_START, STRETCH_BACK_END, swing)), SEGMENT_LENGTH, STRETCHED_SEGMENT_LENGTH);

        POSE.compute();
        POSITIONS[0].set(0.0F, 0.0F, LASH_SINK - LASH_START);

        for (int index = 0; index < SEGMENTS; index++) {
            Quaternionf turn = TURNS[index];

            if (BONES[index] < 0)
                turn.identity();
            else
                POSE.transform(BONES[index]).getNormalizedRotation(turn);

            if (mirror)
                turn.set(turn.x, -turn.y, -turn.z, turn.w);

            turn.premul(LASH);

            if (index < EASED_SEGMENTS)
                NO_TURN.slerp(turn, (index + 1.0F) / (EASED_SEGMENTS + 1.0F), turn);

            turn.transform(STEP.set(0.0F, 0.0F, -length));
            POSITIONS[index].add(STEP, POSITIONS[index + 1]);
        }

        TURNS[SEGMENTS].set(TURNS[SEGMENTS - 1]);

        for (int index = SEGMENTS - 1; index > 0; index--) {
            TURNS[index].slerp(TURNS[index - 1], 0.5F);
        }

        TURNS[0].slerp(NO_TURN, 0.5F);
    }

    /**
     * Returns the loaded model, prepared again after a resource reload.
     *
     * @return the model, or {@code null} if it is missing
     */
    @Nullable
    private static WhipModel currentModel() {
        AzBakedModel baked = AzBakedModelCache.getInstance().getNullable(MODEL);

        if (baked == null)
            return null;

        if (model == null || model.source() != baked)
            model = WhipModel.of(baked);

        return model;
    }

    /**
     * Reads the fraction of the current tick an entity is drawn at.
     *
     * @param entity the entity
     * @return the fraction, 1 while the entity is frozen by {@code /tick freeze}
     */
    private static float partialTick(LivingEntity entity) {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(!entity.level().tickRateManager().isEntityFrozen(entity));
    }

    /**
     * Reads how far the swing of one arm is.
     *
     * @param entity      the entity
     * @param arm         the arm
     * @param partialTick fraction of the current tick
     * @return 0 at rest or while the other arm swings, up to 1 at the end of the swing
     */
    private static float swingOf(LivingEntity entity, HumanoidArm arm, float partialTick) {
        InteractionHand hand = arm == entity.getMainArm() ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        InteractionHand swinging = entity.swingingArm == null ? InteractionHand.MAIN_HAND : entity.swingingArm;

        return hand == swinging ? entity.getAttackAnim(partialTick) : 0.0F;
    }

    /**
     * Tells how much the lash follows the view of the entity up and down: only while it flies at the target.
     *
     * @param swing progress of the swing
     * @return the share, 0 to 1
     */
    private static float aimShare(float swing) {
        return smooth(AIM_START, AIM_FULL, swing) * (1.0F - smooth(AIM_BACK_START, AIM_BACK_END, swing));
    }

    /**
     * Tells how much the swing has taken over from the pose at rest.
     *
     * @param swing progress of the swing
     * @return the share, 0 to 1
     */
    private static float strikeShare(float swing) {
        return smooth(STRIKE_START, STRIKE_FULL, swing) * (1.0F - smooth(STRIKE_BACK_START, STRIKE_BACK_END, swing));
    }

    /**
     * Grows smoothly from 0 to 1 between two values.
     *
     * @param start value where it is still 0
     * @param end   value where it reaches 1
     * @param value the value
     * @return the smooth share of the way
     */
    private static float smooth(float start, float end, float value) {
        float share = Mth.clamp((value - start) / (end - start), 0.0F, 1.0F);

        return Easing.smooth(share);
    }
}
