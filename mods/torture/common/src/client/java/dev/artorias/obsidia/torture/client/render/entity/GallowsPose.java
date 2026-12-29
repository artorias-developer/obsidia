package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Sacks;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Pose of a prisoner held by a gallows: standing straight in its rest pose, the arms along the body. On the stool it
 * turns its head and looks down, the noose turning with it ({@link #getHeadTurn}); a hanged one looks ahead. Once the stool is kicked away the whole body swings with the
 * noose around the bottom of the beam ({@link GallowsBlockEntity#getSwing}), every frame and for every entity the same
 * way, so every player sees the same, and a living hanged entity struggles with its legs and arms
 * ({@link #apply}); a four-legged model (the creeper) kicks with its hind legs too, and while it stands on the stool
 * its legs are drawn together under the body, so they stand on it. The size of the head as drawn is noted on the seat
 * ({@link GallowsSeatEntity#setHead}), so the gallows fits its noose to it. All of it costs a held entity only: vanilla's
 * poses are restored after drawing, since the model is shared by every entity of the renderer.
 */
public final class GallowsPose {
    private static final float PIXELS_PER_BLOCK = (float) ModelUnits.PIXELS_PER_BLOCK;
    private static final float MODEL_ORIGIN = PrisonerParts.MODEL_ORIGIN * PIXELS_PER_BLOCK;
    private static final float PIVOT_ABOVE_FEET = (float) (60.0 / ModelUnits.PIXELS_PER_BLOCK - GallowsSeatEntity.STOOL_TOP);
    private static final Map<ModelPart, float[]> PARTS = new WeakHashMap<>();
    private static final float[] DEFAULT_HEAD = {-4.0F, 4.0F, -8.0F, 0.0F, -4.0F, 4.0F};
    private static final int MIN_X = 0;
    private static final int MAX_X = 1;
    private static final int MIN_Y = 2;
    private static final int MAX_Y = 3;
    private static final int MIN_Z = 4;
    private static final int MAX_Z = 5;

    private static final float KICK_HERTZ = 1.8F;
    private static final float KICK_DRIFT = 0.8F;
    private static final float KICK_DRIFT_HERTZ = 0.3F;
    private static final float SPREAD_HERTZ = 1.1F;
    private static final float ARM_HERTZ = 0.8F;
    private static final float FLAIL_HERTZ = 1.6F;
    private static final float PHASE_ARMS = 1.3F;
    private static final float LEG_KICK = 40.0F * Mth.DEG_TO_RAD;
    private static final float LEG_SPREAD = 8.0F * Mth.DEG_TO_RAD;
    private static final float ARM_RAISE = 30.0F * Mth.DEG_TO_RAD;
    private static final float ARM_FLAIL = 12.0F * Mth.DEG_TO_RAD;
    private static final float CROSSED_ARMS = 15.0F * Mth.DEG_TO_RAD;

    private static final float MAX_HEAD_DOWN = 25.0F;

    private static final Quaternionf SWING = new Quaternionf();
    private static final Vector3f ANGLES = new Vector3f();

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private GallowsPose() {
    }

    /**
     * Poses the parts of a model for an entity held by a gallows, after vanilla's {@code setupAnim}: the rest pose, on
     * the stool with the head turned to where the entity looks ({@link #getHeadTurn}) and down, never up, where the rope
     * behind the head is. A hanged entity that still has strength struggles ({@link GallowsBlockEntity#getStruggle}): the
     * legs kick back and forth in turn and spread, the arms twitch up towards the rope and out, in the same bursts as
     * the body sways. The head stays still in the noose.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    public static void apply(EntityModel<?> model, LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof GallowsSeatEntity seat))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        parts.resetPose();

        if (seat.getPrison() instanceof GallowsBlockEntity gallows) {
            float standing = gallows.getStanding(partialTick);

            if (parts.isFourLegged()) {
                standOnStool(parts.rightLeg(), true, standing);
                standOnStool(parts.leftLeg(), true, standing);
                standOnStool(parts.rightHindLeg(), false, standing);
                standOnStool(parts.leftHindLeg(), false, standing);
            }

            if (parts.head() != null) {
                float nod = Mth.clamp(Mth.lerp(partialTick, entity.xRotO, entity.getXRot()), 0.0F, MAX_HEAD_DOWN);

                parts.head().xRot = standing * nod * Mth.DEG_TO_RAD;
                parts.head().yRot = getHeadTurn(gallows, entity, partialTick);
            }

            struggle(parts, gallows, entity, partialTick);
        }

        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Returns how far the head of an entity held by a gallows is turned from its body, as drawn: as vanilla turns it,
     * within {@link Leading#MAX_HEAD_TURN}, and back to the front once the stool is kicked away
     * ({@link GallowsBlockEntity#getStanding}). The renderer of the gallows turns the noose by the same angle, so it
     * stays tight on the head.
     *
     * @param gallows     the gallows
     * @param entity      the prisoner
     * @param partialTick fraction of the current tick
     * @return the turn to the right, in radians
     */
    public static float getHeadTurn(GallowsBlockEntity gallows, LivingEntity entity, float partialTick) {
        float turn = Mth.rotLerp(partialTick, entity.yHeadRotO, entity.yHeadRot) - Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);

        return gallows.getStanding(partialTick) * Leading.limitHeadTurn(Mth.wrapDegrees(turn)) * Mth.DEG_TO_RAD;
    }

    /**
     * Moves the legs and the arms of a hanged entity by its struggle, from its rest pose; the hind legs of a
     * four-legged model kick crosswise to the front ones.
     *
     * @param parts       parts of its model in their rest pose
     * @param gallows     the gallows it hangs from
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    private static void struggle(PrisonerParts parts, GallowsBlockEntity gallows, LivingEntity entity, float partialTick) {
        float strength = gallows.getStruggle(partialTick, entity);

        if (strength <= 0.0F)
            return;

        float seconds = gallows.getKickTicks(partialTick) / SharedConstants.TICKS_PER_SECOND;
        float phase = GallowsBlockEntity.getStrugglePhase(entity);
        float burst = strength * GallowsBlockEntity.getStruggleBurst(seconds, phase);
        float kick = seconds * KICK_HERTZ * Mth.TWO_PI + phase;
        float offset = Mth.PI + KICK_DRIFT * Mth.sin(seconds * KICK_DRIFT_HERTZ * Mth.TWO_PI + phase);

        turn(parts.rightLeg(), burst * LEG_KICK * Mth.sin(kick), burst * LEG_SPREAD * wave(seconds, SPREAD_HERTZ, phase));
        turn(parts.leftLeg(), burst * LEG_KICK * Mth.sin(kick + offset),
                -burst * LEG_SPREAD * wave(seconds, SPREAD_HERTZ, phase + offset));
        turn(parts.rightHindLeg(), burst * LEG_KICK * Mth.sin(kick + offset), burst * LEG_SPREAD * wave(seconds, SPREAD_HERTZ, phase + offset));
        turn(parts.leftHindLeg(), burst * LEG_KICK * Mth.sin(kick), -burst * LEG_SPREAD * wave(seconds, SPREAD_HERTZ, phase));
        turn(parts.rightArm(), -burst * ARM_RAISE * wave(seconds, ARM_HERTZ, phase * PHASE_ARMS),
                burst * ARM_FLAIL * wave(seconds, FLAIL_HERTZ, phase));
        turn(parts.leftArm(), -burst * ARM_RAISE * wave(seconds, ARM_HERTZ, phase * PHASE_ARMS + offset),
                -burst * ARM_FLAIL * wave(seconds, FLAIL_HERTZ, phase + offset));
        turn(parts.crossedArms(), -burst * CROSSED_ARMS * wave(seconds, ARM_HERTZ, phase), 0.0F);
    }

    /**
     * Moves a leg of a four-legged model standing on the stool to the middle of the stool (the origin of the model): a
     * front leg with its back, a hind leg with its front there, so the legs meet under the body and stand on the stool.
     *
     * @param leg   the leg, or {@code null}
     * @param front whether it is a front leg
     * @param share how far it is moved there from its rest pose, 0 to 1
     */
    private static void standOnStool(@Nullable ModelPart leg, boolean front, float share) {
        if (leg != null)
            leg.z = Mth.lerp(share, leg.z, front ? -PrisonerParts.back(leg) : -PrisonerParts.front(leg));
    }

    /**
     * Turns a part further from its pose: forwards for a negative X, outwards for a positive Z on the right.
     *
     * @param part the part, or {@code null} if the model has none
     * @param x    added turn around X, in radians
     * @param z    added turn around Z, in radians
     */
    private static void turn(@Nullable ModelPart part, float x, float z) {
        if (part == null)
            return;

        part.xRot += x;
        part.zRot += z;
    }

    /**
     * Returns a wave between 0 and 1.
     *
     * @param seconds seconds since the kick
     * @param hertz   frequency of the wave
     * @param phase   phase of the wave, in radians
     * @return the value of the wave
     */
    private static float wave(float seconds, float hertz, float phase) {
        return 0.5F + 0.5F * Mth.sin(seconds * hertz * Mth.TWO_PI + phase);
    }

    /**
     * Notes the head of an entity held by a gallows on its seat, as the model draws it with the renderer's scale: the
     * heights of its bottom and its top above the feet and its extent around them, in the space of the gallows; and
     * the front of its body (of the head, for a model without one). A sack over the head counts as part of it, so the
     * noose lies on the cloth.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void measure(EntityModel<?> model, LivingEntity entity) {
        if (!(entity.getVehicle() instanceof GallowsSeatEntity seat))
            return;

        PrisonerParts parts = PrisonerParts.of(model);
        ModelPart head = parts == null ? null : parts.head();

        if (head == null)
            return;

        float[] box = PARTS.computeIfAbsent(head, GallowsPose::measurePart);
        float scale = PrisonerParts.getScale() / PIXELS_PER_BLOCK;
        boolean sacked = Sacks.isSacked(entity);
        float gap = sacked ? SackLayer.GAP : 0.0F;
        float half = (Math.max(-box[MIN_X], box[MAX_X]) + gap) * scale;

        seat.setHead((MODEL_ORIGIN - box[MAX_Y]) * scale, (MODEL_ORIGIN - box[MIN_Y] + (sacked ? SackLayer.TOP_GAP : 0.0F)) * scale, -half, half,
                (box[MAX_Z] + gap) * scale);

        seat.setHandsFree(parts.rightArm() != null && parts.rightArm().visible);

        ModelPart body = parts.body();

        seat.setBodyFront((body == null ? box : PARTS.computeIfAbsent(body, GallowsPose::measurePart))[MIN_Z] * scale);
    }

    /**
     * Measures the own cubes of a head or a body in its rest pose, once per model part, in model pixels from the origin
     * of the model (Y pointing down).
     *
     * @param part the head or the body
     * @return least and greatest X, least and greatest Y, least and greatest Z
     */
    private static float[] measurePart(ModelPart part) {
        PartPose rest = part.getInitialPose();
        float[] box = {Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE};

        part.visit(new PoseStack(), (pose, path, index, cube) -> {
            if (!path.isEmpty())
                return;

            box[MIN_X] = Math.min(box[MIN_X], rest.x + cube.minX);
            box[MAX_X] = Math.max(box[MAX_X], rest.x + cube.maxX);
            box[MIN_Y] = Math.min(box[MIN_Y], rest.y + cube.minY);
            box[MAX_Y] = Math.max(box[MAX_Y], rest.y + cube.maxY);
            box[MIN_Z] = Math.min(box[MIN_Z], rest.z + cube.minZ);
            box[MAX_Z] = Math.max(box[MAX_Z], rest.z + cube.maxZ);
        });

        return box[MIN_X] > box[MAX_X] ? DEFAULT_HEAD : box;
    }

    /**
     * Swings the drawn body of an entity held by a gallows around the bottom of the beam, as far as the noose swings:
     * sideways, twisting and forwards, turned in the order AzureLib turns the noose bone, so body and noose stay
     * together. Called with the pose stack at the feet, before vanilla turns and scales the model.
     *
     * @param poseStack   pose stack at the feet of the entity
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    public static void swing(PoseStack poseStack, LivingEntity entity, float partialTick) {
        if (findSwing(entity, partialTick) == null)
            return;

        poseStack.translate(0.0F, PIVOT_ABOVE_FEET, 0.0F);
        poseStack.mulPose(SWING);
        poseStack.translate(0.0F, -PIVOT_ABOVE_FEET, 0.0F);
    }

    /**
     * Moves the eyes of an entity held by a gallows as its drawn body swings ({@link #swing}), for the view in first
     * person.
     *
     * @param eyes        the eyes seen from the feet of the entity, moved to where the swinging body has them
     * @param entity      the entity
     * @param partialTick fraction of the current tick
     * @return the turn of the body in the level, valid until the next call, or {@code null} if it does not swing
     */
    public static @Nullable Quaternionf swingEyes(Vector3f eyes, Entity entity, float partialTick) {
        if (!(entity instanceof LivingEntity living) || findSwing(living, partialTick) == null)
            return null;

        eyes.sub(0.0F, PIVOT_ABOVE_FEET, 0.0F).rotate(SWING).add(0.0F, PIVOT_ABOVE_FEET, 0.0F);
        return SWING;
    }

    /**
     * Turns the view of an entity held by a gallows with its swinging body in first person, against the swing, since the
     * level moves the other way before its eyes. Called once vanilla has turned the view to where the entity looks.
     *
     * @param poseStack   pose stack of the view
     * @param entity      the entity
     * @param partialTick fraction of the current tick
     */
    public static void swingView(PoseStack poseStack, Entity entity, float partialTick) {
        if (entity instanceof LivingEntity living && findSwing(living, partialTick) != null)
            poseStack.mulPose(SWING.conjugate());
    }

    /**
     * Finds how far the body of an entity held by a gallows is turned around the bottom of the beam now.
     *
     * @param entity      the entity
     * @param partialTick fraction of the current tick
     * @return the turn in the level, valid until the next call, or {@code null} if it does not swing
     */
    private static @Nullable Quaternionf findSwing(LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof GallowsSeatEntity seat) || !(seat.getPrison() instanceof GallowsBlockEntity gallows)
                || !gallows.getSwing(partialTick, entity, ANGLES))
            return null;

        Direction left = seat.getDirection().getClockWise();
        Direction back = seat.getDirection().getOpposite();

        return SWING.rotationAxis(ANGLES.z, back.getStepX(), 0.0F, back.getStepZ())
                .rotateY(ANGLES.y)
                .rotateAxis(ANGLES.x, left.getStepX(), 0.0F, left.getStepZ());
    }

    /**
     * Gives the model its rest pose back after an entity held by a gallows was drawn with it.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void restore(EntityModel<?> model, LivingEntity entity) {
        if (!Gallows.isHeld(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        parts.resetPose();
        PrisonerParts.copyToOuterParts(model);
    }
}
