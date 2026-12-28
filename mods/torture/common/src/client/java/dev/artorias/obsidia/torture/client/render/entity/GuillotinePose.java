package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.artorias.obsidia.core.api.ModelUnits;
import dev.artorias.obsidia.torture.block.GuillotineBlade;
import dev.artorias.obsidia.torture.block.GuillotineBlock;
import dev.artorias.obsidia.torture.capture.Guillotines;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;

/**
 * Pose of a prisoner held by a guillotine: lying face down on the bench, the body straight in its rest pose, the arms
 * along it, the neck in the hole of the boards under the blade ({@link GuillotineSeatEntity#getNeck}) and the head over
 * the basket. The whole model is turned forward around its neck, every frame and for every entity the same way, so every
 * player sees the same; only the head turns, within the room the boards leave. A four-legged model (the creeper) has its
 * front legs moved back in line with the body, so they lie on the bench with it instead of reaching into it, and its
 * hind legs on top of them. When the blade has killed the prisoner,
 * its head is not drawn while it dies. All of it costs a held entity only: vanilla's poses are restored after drawing,
 * since the model is shared by every entity of the renderer.
 */
public final class GuillotinePose {
    private static final float PIXELS_PER_BLOCK = (float) ModelUnits.PIXELS_PER_BLOCK;
    private static final Quaternionf LYING = Axis.XP.rotationDegrees(90.0F);
    private static final float MAX_HEAD_NOD = 25.0F * Mth.DEG_TO_RAD;
    private static final float MAX_HEAD_TURN = Leading.MAX_HEAD_TURN * Mth.DEG_TO_RAD;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private GuillotinePose() {
    }

    /**
     * Poses the parts of a model for an entity held by a guillotine, after vanilla's {@code setupAnim}: the rest pose
     * with the turn of the head kept within its room, the head hidden once the blade has killed it.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void apply(EntityModel<?> model, LivingEntity entity) {
        if (!Guillotines.isHeld(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        ModelPart head = parts.head();
        float nod = head == null ? 0.0F : Mth.clamp(head.xRot, -MAX_HEAD_NOD, MAX_HEAD_NOD);
        float turn = head == null ? 0.0F : Mth.clamp(PrisonerParts.wrap(head.yRot), -MAX_HEAD_TURN, MAX_HEAD_TURN);

        parts.resetPose();

        if (head != null)
            head.setRotation(nod, turn, 0.0F);

        if (parts.isFourLegged() && parts.body() != null) {
            alignWithBody(parts.rightLeg(), parts.body());
            alignWithBody(parts.leftLeg(), parts.body());
        }

        PrisonerParts.copyToOuterParts(model);

        if (head != null && isBeheaded(entity))
            setHeadVisible(model, head, false);
    }

    /**
     * Lays the model of an entity held by a guillotine down, after vanilla turned it to its body and moved it to model
     * space: the model is turned forward around its neck by a quarter turn, face down, and the neck is put into the hole
     * of the boards.
     *
     * @param poseStack   pose stack in model space
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    public static void layDown(PoseStack poseStack, EntityModel<?> model, LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof GuillotineSeatEntity seat))
            return;

        PrisonerParts parts = PrisonerParts.of(model);
        ModelPart neck = parts == null ? null : parts.head() != null ? parts.head() : parts.body();

        if (neck == null)
            return;

        Vec3 offset = seat.getNeck().subtract(entity.getPosition(partialTick));
        Direction front = seat.getDirection();
        Direction right = front.getClockWise();
        double side = offset.x * right.getStepX() + offset.z * right.getStepZ();
        double back = -(offset.x * front.getStepX() + offset.z * front.getStepZ());
        float scale = PrisonerParts.getScale();
        PartPose rest = neck.getInitialPose();

        poseStack.translate(-side / scale, PrisonerParts.MODEL_ORIGIN - offset.y / scale, back / scale);
        poseStack.mulPose(LYING);
        poseStack.translate(-rest.x / PIXELS_PER_BLOCK, -rest.y / PIXELS_PER_BLOCK, -rest.z / PIXELS_PER_BLOCK);
    }

    /**
     * Gives the model its rest pose back after an entity held by a guillotine was drawn with it, and its head.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void restore(EntityModel<?> model, LivingEntity entity) {
        if (!Guillotines.isHeld(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        parts.resetPose();
        PrisonerParts.copyToOuterParts(model);

        if (parts.head() != null && isBeheaded(entity))
            setHeadVisible(model, parts.head(), true);
    }

    /**
     * Moves a front leg of a four-legged model in its rest pose so that its front is flush with the front of the body.
     *
     * @param leg  the leg, or {@code null}
     * @param body the body
     */
    private static void alignWithBody(@Nullable ModelPart leg, ModelPart body) {
        if (leg != null)
            leg.z = body.z + PrisonerParts.front(body) - PrisonerParts.front(leg);
    }

    /**
     * Shows or hides the head of a model and the hat that covers it.
     *
     * @param model   the model
     * @param head    its head
     * @param visible whether they are drawn
     */
    private static void setHeadVisible(EntityModel<?> model, ModelPart head, boolean visible) {
        head.visible = visible;

        if (model instanceof HumanoidModel<?> humanoid)
            humanoid.hat.visible = visible;
    }

    /**
     * Tells whether a held entity was killed by the blade: it dies while the blade of its guillotine is down. Read from
     * synced state alone.
     *
     * @param entity the held entity
     * @return {@code true} if its head is off
     */
    static boolean isBeheaded(LivingEntity entity) {
        if (!entity.isDeadOrDying() || !(entity.getVehicle() instanceof GuillotineSeatEntity seat))
            return false;

        BlockState state = seat.level().getBlockState(seat.blockPosition());

        return state.getBlock() instanceof GuillotineBlock && state.getValue(GuillotineBlock.BLADE) == GuillotineBlade.DOWN;
    }
}
