package dev.artorias.obsidia.torture.client.render.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.artorias.obsidia.core.api.Easing;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.entity.BurningStakeSeatEntity;
import dev.artorias.obsidia.torture.entity.CageSeatEntity;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import dev.artorias.obsidia.torture.entity.IronMaidenSeatEntity;
import dev.artorias.obsidia.torture.entity.PillorySeatEntity;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Moves of a prisoner getting out of a prison block alone, one set for each block, added to the pose of the block. The
 * whole body works, not only the limbs: the body moves around what the block holds and the legs, planted on the ground,
 * follow it. They go in heaves of {@link PrisonSeatEntity#HEAVE_TICKS}, in time with the sounds: the prisoner gathers
 * itself, throws its weight into it at once, rattles until the strength fades and rests for a moment; every other heave
 * is another one. All of it is told from the start of the attempt, the same on every client, and eased in and out
 * ({@link PrisonSeatEntity#getStruggle}).
 */
public final class EscapePose {
    private static final float WIND_END = 9.0F;
    private static final float JERK_START = 12.0F;
    private static final float JERK_TICKS = 3.0F;
    private static final float FADE_START = 24.0F;
    private static final float FADE_TICKS = 10.0F;
    private static final float RATTLE_TICKS = 5.0F;
    private static final float RATTLE_FADE = 16.0F;
    private static final float FLUTTER_TICKS = 8.0F;
    private static final float ROLL_TICKS = 12.0F;
    private static final float GROUND = 24.0F;
    private static final float HAND = 10.0F;
    private static final float BARS = 7.8F;
    private static final float GRIP_SIDE = 4.2F;
    private static final float THROAT_SIDE = 1.3F;
    private static final float THROAT_Y = 1.6F;
    private static final float THROAT_Z = -4.6F;
    private static final float NOOSE_PULL = 1.5F;
    private static final float CLUTCH_OUT = 0.5F;
    private static final float CLUTCH_DOWN = 2.2F;
    private static final float CLUTCH_BACK = 1.5F;
    private static final float CLUTCH_LENGTH = 0.8F;
    private static final float MAX_HEAD_TURN = 60.0F;
    private static final float SHAKE_LEAN_WIND = 3.0F;
    private static final float SHAKE_LEAN_JERK = 6.0F;
    private static final float SHAKE_LEAN_RATTLE = 3.0F;
    private static final float KICK_LEAN_WIND = 2.0F;
    private static final float KICK_LEAN_JERK = 6.0F;
    private static final float BARS_BACK = 0.3F;
    private static final float SHAKE_BACK_WIND = 1.2F;
    private static final float SHAKE_BACK_JERK = 1.0F;
    private static final float SHAKE_BACK_RATTLE = 1.2F;
    private static final float KICK_BACK_WIND = 0.6F;
    private static final float KICK_BACK_JERK = 1.0F;
    private static final float STANCE_SIDE = 0.5F;
    private static final float STANCE_RIGHT = 2.0F;
    private static final float STANCE_LEFT = 1.5F;
    private static final float KICK_RAISE = 35.0F;
    private static final float KICK_LEG = 44.0F;
    private static final float KICK_LEG_RATTLE = 8.0F;
    private static final float BARS_HEAD = 3.0F;
    private static final float BARS_HEAD_JERK = 7.0F;
    private static final float PULL_WEAK_HAND = 0.25F;
    private static final float PULL_HAND = 3.0F;
    private static final float PULL_HAND_RATTLE = 0.8F;
    private static final float PULL_BODY_WIND = 3.0F;
    private static final float PULL_BODY_JERK = 10.0F;
    private static final float PULL_BODY_RATTLE = 2.0F;
    private static final float PULL_TWIST_WIND = 3.0F;
    private static final float PULL_TWIST_JERK = 8.0F;
    private static final float PULL_BACK = 1.6F;
    private static final float PULL_BRACE_WIND = 0.5F;
    private static final float PULL_BRACE_JERK = 1.7F;
    private static final float PULL_ARM = 12.0F;
    private static final float PULL_ARM_RATTLE = 3.0F;
    private static final float PULL_HEAD_WIND = 6.0F;
    private static final float PULL_HEAD_JERK = 6.0F;
    private static final float PULL_CROSSED = 18.0F;
    private static final float PULL_CROSSED_RATTLE = 6.0F;
    private static final float PUSH_UP_WIND = 6.0F;
    private static final float PUSH_UP_JERK = 20.0F;
    private static final float PUSH_UP_RATTLE = 3.0F;
    private static final float BENCH_KICK_UP_WIND = 3.0F;
    private static final float BENCH_KICK_UP_JERK = 9.0F;
    private static final float BENCH_ROLL = 6.0F;
    private static final float BENCH_FLUTTER = 26.0F;
    private static final float BENCH_LEG_WIND = 4.0F;
    private static final float BENCH_LEG_JERK = 16.0F;
    private static final float BENCH_LEG_OUT = 4.0F;
    private static final float PUSH_ARM = 46.0F;
    private static final float PUSH_ARM_JERK = 16.0F;
    private static final float PUSH_ARM_RATTLE = 3.0F;
    private static final float PUSH_ARM_OUT = 16.0F;
    private static final float PUSH_HEAD_WIND = 4.0F;
    private static final float PUSH_HEAD_JERK = 9.0F;
    private static final float NOOSE_RATTLE = 0.3F;
    private static final float NOOSE_WEAK_HAND = 0.8F;
    private static final float NOOSE_CROSSED = 8.0F;
    private static final float NOOSE_CROSSED_RATTLE = 2.0F;
    private static final float NOOSE_HEAD = 8.0F;
    private static final float NOOSE_HEAD_WIND = 2.0F;
    private static final float NOOSE_HEAD_JERK = 5.0F;
    private static final float CLUTCH_PULL_OUT = 0.3F;
    private static final float CLUTCH_PULL_FRONT = 0.7F;
    private static final float CLUTCH_PULL_DOWN = 0.2F;
    private static final float STRAIN_LEAN = 9.0F;
    private static final float STRAIN_LEAN_RATTLE = 2.0F;
    private static final float STRAIN_TWIST_WIND = 4.0F;
    private static final float STRAIN_TWIST_JERK = 11.0F;
    private static final float STRAIN_FRONT = 0.9F;
    private static final float STRAIN_ARM = 6.0F;
    private static final float STRAIN_ARM_RATTLE = 3.0F;
    private static final float STRAIN_ARM_OUT = 5.0F;
    private static final float STRAIN_CROSSED = 9.0F;
    private static final float STRAIN_CROSSED_RATTLE = 4.0F;
    private static final float STRAIN_KNEE_WIND = 34.0F;
    private static final float STRAIN_KNEE_JERK = 8.0F;
    private static final float STRAIN_HEAD_WIND = 3.0F;
    private static final float STRAIN_HEAD_JERK = 10.0F;
    private static final float STAMP_LEG = 24.0F;
    private static final float STAMP_HEAD_WIND = 5.0F;
    private static final float STAMP_HEAD_JERK = 8.0F;
    private static final Quaternionf TURN = new Quaternionf();
    private static final Vector3f POINT = new Vector3f();

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private EscapePose() {
    }

    /**
     * Adds the moves to the pose of an entity that tries to get out, after the pose of its block. Any other entity costs
     * a field read and a type check.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    public static void apply(EntityModel<?> model, LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof PrisonSeatEntity seat))
            return;

        float share = seat.getStruggle(partialTick);
        PrisonerParts parts = share == 0.0F ? null : PrisonerParts.of(model);

        if (parts == null || parts.body() == null)
            return;

        if (seat instanceof CageSeatEntity && parts.head() != null) {
            float turn = parts.head().yRot * Mth.RAD_TO_DEG - getTurnToDoor(seat, entity, partialTick);
            float limited = Mth.clamp(Mth.wrapDegrees(turn), -MAX_HEAD_TURN, MAX_HEAD_TURN);

            parts.head().yRot = Mth.lerp(share, parts.head().yRot, limited * Mth.DEG_TO_RAD);
        }

        move(parts, seat, share, seat.getStruggleTicks(partialTick));
        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Turns a player shaking the bars of a cage to its door, wherever it looks, so the hands meet the bars. Called once
     * per drawn entity, in model space.
     *
     * @param poseStack   pose stack in model space
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    public static void turnToDoor(PoseStack poseStack, LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof CageSeatEntity seat))
            return;

        float share = seat.getStruggle(partialTick);

        if (share > 0.0F)
            poseStack.mulPose(TURN.rotationY(share * getTurnToDoor(seat, entity, partialTick) * Mth.DEG_TO_RAD));
    }

    /**
     * Returns the angle from the body of a prisoner to the front of its block.
     *
     * @param seat        the seat
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     * @return the angle, -180 to 180 degrees
     */
    private static float getTurnToDoor(PrisonSeatEntity seat, LivingEntity entity, float partialTick) {
        return Mth.wrapDegrees(seat.getDirection().toYRot() - Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot));
    }

    /**
     * Returns how far a prisoner on the gallows pulls the front of the noose off its neck, for the rope to follow its hands.
     *
     * @param seat        the seat
     * @param partialTick fraction of the current tick
     * @return the distance in model pixels, 0 unless it is getting out and has hands
     */
    public static float getNoosePull(GallowsSeatEntity seat, float partialTick) {
        float share = seat.hasHandsFree() ? seat.getStruggle(partialTick) : 0.0F;

        return share == 0.0F ? 0.0F : NOOSE_PULL * share * getJerk(seat.getStruggleTicks(partialTick) % PrisonSeatEntity.HEAVE_TICKS);
    }

    /**
     * Returns how hard the prisoner throws itself into a heave at a moment of it.
     *
     * @param heave ticks since the start of the heave
     * @return the strength, 0 to 1
     */
    private static float getJerk(float heave) {
        return smooth((heave - JERK_START) / JERK_TICKS) * (1.0F - smooth((heave - FADE_START) / FADE_TICKS));
    }

    /**
     * Adds the moves of one moment to the parts of a model.
     *
     * @param parts the parts, with a body
     * @param seat  the seat, which tells the block
     * @param share how far the prisoner is in its struggle, 0 to 1
     * @param ticks ticks since the start
     */
    private static void move(PrisonerParts parts, PrisonSeatEntity seat, float share, float ticks) {
        float heave = ticks % PrisonSeatEntity.HEAVE_TICKS;
        float wind = share * smooth(heave / WIND_END) * (1.0F - smooth((heave - JERK_START) / JERK_TICKS));
        float jerk = share * getJerk(heave);
        float after = heave - JERK_START - JERK_TICKS;
        float rattle = after <= 0.0F ? 0.0F : jerk * Mth.sin(after * Mth.TWO_PI / RATTLE_TICKS) * Math.max(0.0F, 1.0F - after / RATTLE_FADE);
        float side = (int) (ticks / PrisonSeatEntity.HEAVE_TICKS) % 2 == 0 ? 1.0F : -1.0F;

        if (parts.isFourLegged()) {
            stamp(parts, wind, jerk, ticks);
            return;
        }

        if (seat instanceof CageSeatEntity)
            shakeBars(parts, share, wind, jerk, rattle, side > 0.0F);
        else if (seat instanceof PillorySeatEntity)
            pullOut(parts, wind, jerk, rattle, side);
        else if (seat instanceof GuillotineSeatEntity)
            pushOff(parts, share, wind, jerk, rattle, side, ticks);
        else if (seat instanceof GallowsSeatEntity)
            openNoose(parts, share, wind, jerk, rattle, side);
        else if (seat instanceof BurningStakeSeatEntity)
            strainRope(parts, wind, jerk, rattle, side);
        else if (seat instanceof IronMaidenSeatEntity && isBetweenDoors(seat.getPrison()))
            strainRope(parts, wind, jerk, rattle, side);
    }

    /**
     * Gives the model its rest pose back after a player shaking the bars of a cage was drawn with it: vanilla does not
     * set every turn again. The other blocks give their model the rest pose back by themselves. Called after the flinch
     * was taken off.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick, the same as when the moves were added
     */
    public static void restore(EntityModel<?> model, LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof CageSeatEntity seat) || seat.getStruggle(partialTick) == 0.0F)
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        parts.resetPose();
        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Eases a share in and out.
     *
     * @param share the share, limited to 0..1
     * @return the eased share
     */
    private static float smooth(float share) {
        return Easing.smooth(Mth.clamp(share, 0.0F, 1.0F));
    }

    /**
     * Cage: the hands hold the bars of the door. One heave throws the body back and shakes them, the other one leans
     * back and kicks the door. The hands slide along the bars as the body moves, never through them.
     *
     * @param parts  the parts of the model
     * @param share  how far the hands are at the bars
     * @param wind   how far it gathers itself
     * @param jerk   how hard it throws itself
     * @param rattle shaking after it, -1 to 1
     * @param shake  whether it shakes the bars, otherwise it kicks
     */
    private static void shakeBars(PrisonerParts parts, float share, float wind, float jerk, float rattle, boolean shake) {
        ModelPart body = parts.body();
        ModelPart leg = parts.rightLeg();
        float hip = leg == null ? GROUND / 2.0F : leg.getInitialPose().y - body.getInitialPose().y;
        float lean = (shake ? SHAKE_LEAN_WIND * wind - SHAKE_LEAN_JERK * jerk + SHAKE_LEAN_RATTLE * rattle
                : -KICK_LEAN_WIND * wind - KICK_LEAN_JERK * jerk) * Mth.DEG_TO_RAD;
        float back = BARS_BACK * share + (shake ? -SHAKE_BACK_WIND * wind + SHAKE_BACK_JERK * jerk - SHAKE_BACK_RATTLE * rattle
                : KICK_BACK_WIND * wind + KICK_BACK_JERK * jerk);

        body.xRot += lean;
        body.y += hip * (1.0F - Mth.cos(lean));
        body.z += back - hip * Mth.sin(lean);
        attachAll(parts);
        grip(parts.rightArm(), -GRIP_SIDE, share);
        grip(parts.leftArm(), GRIP_SIDE, share);
        plant(parts.rightLeg(), -STANCE_SIDE * share, -STANCE_RIGHT * share, share);
        plant(parts.leftLeg(), STANCE_SIDE * share, STANCE_LEFT * share, share);

        if (!shake) {
            turn(leg, KICK_RAISE * wind, 0.0F, 0.0F);
            reach(leg, jerk, -KICK_LEG + KICK_LEG_RATTLE * rattle, 0.0F, 0.0F);
        }

        turn(parts.head(), BARS_HEAD * share + BARS_HEAD_JERK * jerk, 0.0F, 0.0F);
    }

    /**
     * Pillory: the prisoner drops its weight back with the feet braced forward, the hips a little to one side, and the hand
     * of that side is dragged back in its hole. The neck and the wrists stay in the holes.
     *
     * @param parts  the parts of the model
     * @param wind   how far it gathers itself
     * @param jerk   how hard it throws itself
     * @param rattle shaking after it, -1 to 1
     * @param side   1 for the right hand, -1 for the left one
     */
    private static void pullOut(PrisonerParts parts, float wind, float jerk, float rattle, float side) {
        ModelPart body = parts.body();
        float right = side > 0.0F ? 1.0F : PULL_WEAK_HAND;
        float left = 1.0F + PULL_WEAK_HAND - right;
        float pull = PULL_HAND * jerk - PULL_HAND_RATTLE * rattle;

        turn(body, -PULL_BODY_WIND * wind - PULL_BODY_JERK * jerk + PULL_BODY_RATTLE * rattle,
                side * (PULL_TWIST_WIND * wind - PULL_TWIST_JERK * jerk), 0.0F);
        body.z += PULL_BACK * jerk;
        brace(parts.rightLeg(), body, -PULL_BRACE_WIND * wind - PULL_BRACE_JERK * jerk);
        brace(parts.leftLeg(), body, PULL_BRACE_WIND * wind + PULL_BRACE_JERK * jerk);
        slideBack(parts.rightArm(), pull * right - wind);
        slideBack(parts.leftArm(), pull * left - wind);
        turn(parts.rightArm(), 0.0F, 0.0F, (PULL_ARM * jerk + PULL_ARM_RATTLE * rattle) * right);
        turn(parts.leftArm(), 0.0F, 0.0F, -(PULL_ARM * jerk + PULL_ARM_RATTLE * rattle) * left);
        turn(parts.head(), PULL_HEAD_WIND * wind - PULL_HEAD_JERK * jerk, 0.0F, 0.0F);

        if (parts.crossedArms() != null)
            turn(parts.crossedArms(), -PULL_CROSSED * jerk + PULL_CROSSED_RATTLE * rattle, 0.0F, 0.0F);
    }

    /**
     * Guillotine: the hands are set on the beams of the frame beside the bench. One heave pushes the hips up off the bench,
     * on the toes, the other one rolls the body and kicks with both legs. The neck stays in the boards.
     *
     * @param parts  the parts of the model
     * @param share  how far the hands are on the beams
     * @param wind   how far it gathers itself
     * @param jerk   how hard it throws itself
     * @param rattle shaking after it, -1 to 1
     * @param side   1 to push up, -1 to kick
     * @param ticks  ticks since the start
     */
    private static void pushOff(PrisonerParts parts, float share, float wind, float jerk, float rattle, float side, float ticks) {
        ModelPart body = parts.body();
        boolean push = side > 0.0F;
        float up = push ? PUSH_UP_WIND * wind + PUSH_UP_JERK * jerk + PUSH_UP_RATTLE * rattle
                : BENCH_KICK_UP_WIND * wind + BENCH_KICK_UP_JERK * jerk;
        float roll = push ? 0.0F
                : BENCH_ROLL * jerk * Mth.sin((ticks % PrisonSeatEntity.HEAVE_TICKS - JERK_START) * Mth.TWO_PI / ROLL_TICKS);
        float flutter = BENCH_FLUTTER * Mth.sin(ticks * Mth.TWO_PI / FLUTTER_TICKS);

        turn(body, up, roll, 0.0F);
        attach(parts.rightLeg(), body);
        attach(parts.leftLeg(), body);
        attach(parts.crossedArms(), body);
        turn(parts.crossedArms(), up, roll, 0.0F);
        turn(parts.rightLeg(), push ? -up : -BENCH_LEG_WIND * wind + jerk * (BENCH_LEG_JERK - flutter), 0.0F,
                push ? 0.0F : BENCH_LEG_OUT * jerk);
        turn(parts.leftLeg(), push ? -up : -BENCH_LEG_WIND * wind + jerk * (BENCH_LEG_JERK + flutter), 0.0F,
                push ? 0.0F : -BENCH_LEG_OUT * jerk);
        reach(parts.rightArm(), share, -PUSH_ARM - PUSH_ARM_JERK * jerk - PUSH_ARM_RATTLE * rattle, 0.0F, PUSH_ARM_OUT);
        reach(parts.leftArm(), share, -PUSH_ARM - PUSH_ARM_JERK * jerk - PUSH_ARM_RATTLE * rattle, 0.0F, -PUSH_ARM_OUT);
        turn(parts.head(), PUSH_HEAD_WIND * wind - PUSH_HEAD_JERK * jerk, 0.0F, 0.0F);
    }

    /**
     * Gallows: the prisoner stands almost still, for the stool must not tip, both hands clutch the rope at the throat under
     * the raised chin and strain to pull it off the neck, one hand harder than the other.
     *
     * @param parts  the parts of the model
     * @param share  how far the hands are at the rope
     * @param wind   how far it gathers itself
     * @param jerk   how hard it pulls
     * @param rattle shaking after it, -1 to 1
     * @param side   1 for the right hand, -1 for the left one
     */
    private static void openNoose(PrisonerParts parts, float share, float wind, float jerk, float rattle, float side) {
        float pull = NOOSE_PULL * jerk + NOOSE_RATTLE * rattle;

        clutch(parts.rightArm(), share, pull * (side > 0.0F ? 1.0F : NOOSE_WEAK_HAND), -1.0F);
        clutch(parts.leftArm(), share, pull * (side > 0.0F ? NOOSE_WEAK_HAND : 1.0F), 1.0F);
        turn(parts.crossedArms(), -NOOSE_CROSSED * jerk - NOOSE_CROSSED_RATTLE * rattle, 0.0F, 0.0F);
        turn(parts.head(), -NOOSE_HEAD * share + NOOSE_HEAD_WIND * wind - NOOSE_HEAD_JERK * jerk, 0.0F, 0.0F);
    }

    /**
     * Brings the hand of a prisoner on the gallows to the rope at the throat. The arm has no elbow, so the shoulder goes
     * back and the arm is drawn shorter, as if it were bent.
     *
     * @param arm   the arm, or {@code null} if the model has none
     * @param share how far it is at the rope
     * @param pull  how far it pulls the rope off the neck, in model pixels
     * @param out   sign of X away from the body
     */
    private static void clutch(@Nullable ModelPart arm, float share, float pull, float out) {
        if (arm == null)
            return;

        arm.x += share * out * (CLUTCH_OUT + CLUTCH_PULL_OUT * pull);
        arm.y += share * CLUTCH_DOWN;
        arm.z += share * (CLUTCH_BACK - CLUTCH_PULL_FRONT * pull);
        arm.yScale = Mth.lerp(share, 1.0F, CLUTCH_LENGTH);
        POINT.set(out * (THROAT_SIDE + CLUTCH_PULL_OUT * pull) - arm.x, THROAT_Y + CLUTCH_PULL_DOWN * pull - arm.y,
                THROAT_Z - pull - arm.z).normalize();
        reach(arm, share, -(float) Math.acos(POINT.y) * Mth.RAD_TO_DEG, (float) Mth.atan2(-POINT.x, -POINT.z) * Mth.RAD_TO_DEG, 0.0F);
    }

    /**
     * Burning stake, iron maiden: a knee is drawn up, then the body throws itself forwards against the rope, one shoulder first, the
     * other foot stamping. The hips stay at the post, the turns of the rope follow the body and the arms. The same against
     * the straps of an iron maiden; behind its closed doors nobody sees it and it would reach through them, so it stands still.
     *
     * @param parts  the parts of the model
     * @param wind   how far it gathers itself
     * @param jerk   how hard it throws itself
     * @param rattle shaking after it, -1 to 1
     * @param side   1 for the right shoulder, -1 for the left one
     */
    private static void strainRope(PrisonerParts parts, float wind, float jerk, float rattle, float side) {
        ModelPart body = parts.body();
        ModelPart leg = side > 0.0F ? parts.rightLeg() : parts.leftLeg();
        float hip = leg == null ? GROUND / 2.0F : leg.getInitialPose().y - body.getInitialPose().y;
        float lean = (STRAIN_LEAN * jerk - STRAIN_LEAN_RATTLE * rattle) * Mth.DEG_TO_RAD;
        float twist = side * (STRAIN_TWIST_WIND * wind - STRAIN_TWIST_JERK * jerk);

        body.xRot += lean;
        body.yRot += twist * Mth.DEG_TO_RAD;
        body.y += hip * (1.0F - Mth.cos(lean));
        body.z -= hip * Mth.sin(lean) + STRAIN_FRONT * jerk;
        attachAll(parts);
        turn(parts.rightArm(), STRAIN_ARM * side * jerk + STRAIN_ARM_RATTLE * rattle, twist, STRAIN_ARM_OUT * jerk);
        turn(parts.leftArm(), -STRAIN_ARM * side * jerk - STRAIN_ARM_RATTLE * rattle, twist, -STRAIN_ARM_OUT * jerk);
        turn(parts.crossedArms(), STRAIN_CROSSED * jerk - STRAIN_CROSSED_RATTLE * rattle, twist, 0.0F);
        plant(parts.rightLeg(), 0.0F, 0.0F, 1.0F);
        plant(parts.leftLeg(), 0.0F, 0.0F, 1.0F);
        turn(leg, -STRAIN_KNEE_WIND * wind - STRAIN_KNEE_JERK * jerk, 0.0F, 0.0F);
        turn(parts.head(), -STRAIN_HEAD_WIND * wind + STRAIN_HEAD_JERK * jerk, 0.0F, 0.0F);
    }

    /**
     * Any block, a creeper: it has no hands, so it stamps, its head a little raised.
     *
     * @param parts  the parts of the model
     * @param wind   how far it gathers itself
     * @param jerk   how hard it throws itself
     * @param ticks  ticks since the start
     */
    private static void stamp(PrisonerParts parts, float wind, float jerk, float ticks) {
        float step = STAMP_LEG * jerk * Mth.sin(ticks * Mth.TWO_PI / FLUTTER_TICKS);

        turn(parts.head(), STAMP_HEAD_WIND * wind - STAMP_HEAD_JERK * jerk, 0.0F, 0.0F);
        turn(parts.rightLeg(), step, 0.0F, 0.0F);
        turn(parts.leftLeg(), -step, 0.0F, 0.0F);
        turn(parts.rightHindLeg(), -step, 0.0F, 0.0F);
        turn(parts.leftHindLeg(), step, 0.0F, 0.0F);
    }

    /**
     * Moves the head, the arms and the legs to their places at the moved body.
     *
     * @param parts the parts of the model
     */
    private static void attachAll(PrisonerParts parts) {
        attach(parts.head(), parts.body());
        attach(parts.rightArm(), parts.body());
        attach(parts.leftArm(), parts.body());
        attach(parts.crossedArms(), parts.body());
        attach(parts.rightLeg(), parts.body());
        attach(parts.leftLeg(), parts.body());
    }

    /**
     * Moves a part to its place at the moved body, as far from it as in the rest pose; its own turn stays.
     *
     * @param part the part, or {@code null} if the model has none
     * @param body the body
     */
    private static void attach(@Nullable ModelPart part, ModelPart body) {
        if (part == null)
            return;

        PartPose rest = part.getInitialPose();
        PartPose bodyRest = body.getInitialPose();

        TURN.rotationZYX(body.zRot, body.yRot, body.xRot).transform(POINT.set(rest.x - bodyRest.x, rest.y - bodyRest.y, rest.z - bodyRest.z));
        part.setPos(body.x + POINT.x, body.y + POINT.y, body.z + POINT.z);
    }

    /**
     * Points a leg at the place where its foot stands in the rest pose, or a little off it.
     *
     * @param leg   the leg, or {@code null} if the model has none
     * @param x     how far the foot is set aside, in model pixels
     * @param z     how far it is set back
     * @param share how far the leg turns there from its pose
     */
    private static void plant(@Nullable ModelPart leg, float x, float z, float share) {
        if (leg != null)
            point(leg, leg.getInitialPose().x + x, GROUND, leg.getInitialPose().z + z, share);
    }

    /**
     * Braces a leg of a prisoner in the pillory: as the hips sink, the foot slides forward on the ground.
     *
     * @param leg  the leg, or {@code null} if the model has none
     * @param body the body
     * @param out  how far the foot is set aside, in model pixels
     */
    private static void brace(@Nullable ModelPart leg, ModelPart body, float out) {
        if (leg == null)
            return;

        float length = GROUND - leg.getInitialPose().y;
        float ground = leg.y + length;

        attach(leg, body);

        float height = Math.min(length, ground - leg.y);

        point(leg, leg.getInitialPose().x + out, ground, leg.z - Mth.sqrt(length * length - height * height), 1.0F);
    }

    /**
     * Turns a part hanging down so that it points at a place.
     *
     * @param part  the part
     * @param x     the place, in model pixels
     * @param y     the place
     * @param z     the place
     * @param share how far the part turns there from its pose
     */
    private static void point(ModelPart part, float x, float y, float z, float share) {
        POINT.set(x - part.x, y - part.y, z - part.z).normalize();
        part.xRot = Mth.lerp(share, part.xRot, (float) Math.asin(POINT.z));
        part.yRot = Mth.lerp(share, part.yRot, 0.0F);
        part.zRot = Mth.lerp(share, part.zRot, (float) Mth.atan2(-POINT.x, POINT.y));
    }

    /**
     * Raises an arm so that its hand holds a bar in front, as high as the arm reaches there.
     *
     * @param arm   the arm, or {@code null} if the model has none
     * @param x     where the arm ends sideways, in model pixels
     * @param share how far the arm is there
     */
    private static void grip(@Nullable ModelPart arm, float x, float share) {
        if (arm == null)
            return;

        float side = x - arm.x;
        float front = -BARS - arm.z;
        float up = Mth.sqrt(Math.max(1.0F, HAND * HAND - side * side - front * front));

        POINT.set(side, -up, front).normalize();
        arm.xRot = Mth.lerp(share, arm.xRot, -Mth.PI - (float) Math.asin(POINT.z));
        arm.yRot = Mth.lerp(share, arm.yRot, 0.0F);
        arm.zRot = Mth.lerp(share, arm.zRot, (float) Mth.atan2(POINT.x, -POINT.y));
    }

    /**
     * Moves a part from its pose towards another one.
     *
     * @param part  the part, or {@code null} if the model has none
     * @param share how far, 0 to 1
     * @param x     turn around X there, in degrees
     * @param y     turn around Y there
     * @param z     turn around Z there
     */
    private static void reach(@Nullable ModelPart part, float share, float x, float y, float z) {
        if (part == null)
            return;

        part.xRot = Mth.lerp(share, part.xRot, x * Mth.DEG_TO_RAD);
        part.yRot = Mth.lerp(share, part.yRot, y * Mth.DEG_TO_RAD);
        part.zRot = Mth.lerp(share, part.zRot, z * Mth.DEG_TO_RAD);
    }

    /**
     * Turns a part further from its pose.
     *
     * @param part the part, or {@code null} if the model has none
     * @param x    added turn around X, in degrees
     * @param y    added turn around Y
     * @param z    added turn around Z
     */
    private static void turn(@Nullable ModelPart part, float x, float y, float z) {
        if (part == null)
            return;

        part.xRot += x * Mth.DEG_TO_RAD;
        part.yRot += y * Mth.DEG_TO_RAD;
        part.zRot += z * Mth.DEG_TO_RAD;
    }

    /**
     * Moves an arm back along its hole.
     *
     * @param arm    the arm, or {@code null} if the model has none
     * @param pixels how far, in model pixels
     */
    private static void slideBack(@Nullable ModelPart arm, float pixels) {
        if (arm != null)
            arm.z += pixels;
    }

    /**
     * Tells whether the doors of an iron maiden are not shut, so its prisoner can be seen throwing itself about.
     *
     * @param maiden block entity of the iron maiden, or {@code null}
     * @return {@code true} while they are open or move
     */
    private static boolean isBetweenDoors(@Nullable PrisonBlockEntity maiden) {
        return maiden != null && (maiden.isOpen() || maiden.isMoving());
    }
}
