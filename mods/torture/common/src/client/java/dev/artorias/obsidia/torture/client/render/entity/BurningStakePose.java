package dev.artorias.obsidia.torture.client.render.entity;

import dev.artorias.obsidia.torture.block.entity.BurningStakeBlockEntity;
import dev.artorias.obsidia.torture.capture.BurningStakes;
import dev.artorias.obsidia.torture.entity.BurningStakeSeatEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Pose of a prisoner tied to a burning stake: standing straight on the step, its back against the post and its arms
 * drawn back around it, the hands tied behind it, the head turning as vanilla turns it. One the fire of the stake has
 * reached ({@link BurningStakeBlockEntity#isBurning}, the same on every client; the prisoner itself is not set on
 * fire) writhes in agony instead of flinching at each hit of the fire (other hits still
 * make it flinch, {@link HurtPose}): the head thrown back,
 * shaking and thrown from side to side in snaps, all of it weaker as its health runs out until the head hangs, the arms tearing at the rope, the legs drawn up out of the flames by turns. The
 * writhing follows the age of the entity and a phase from its id, so every client shows the same, no two prisoners move
 * alike and nothing is stored or sent. All of it costs a tied entity only: vanilla's poses are restored after drawing, since
 * the model is shared by every entity of the renderer.
 */
public final class BurningStakePose {
    private static final float ARM_BACK = 25.0F * Mth.DEG_TO_RAD;
    private static final float ARM_IN = 14.0F * Mth.DEG_TO_RAD;
    private static final float HEAD_BACK = 30.0F * Mth.DEG_TO_RAD;
    private static final float HEAD_SLUMP = 25.0F * Mth.DEG_TO_RAD;
    private static final float HEAD_SHAKE = 3.0F * Mth.DEG_TO_RAD;
    private static final float HEAD_ROLL = 8.0F * Mth.DEG_TO_RAD;
    private static final float HEAD_TURN = 18.0F * Mth.DEG_TO_RAD;
    private static final float SNAP = 2.0F;
    private static final float SHAKE_SPEED = 1.1F;
    private static final float ARM_PULL = 9.0F * Mth.DEG_TO_RAD;
    private static final float ARM_TWIST = 6.0F * Mth.DEG_TO_RAD;
    private static final float KICK = 30.0F * Mth.DEG_TO_RAD;
    private static final float LEG_SWAY = 4.0F * Mth.DEG_TO_RAD;
    private static final float LEG_OUT = 6.0F * Mth.DEG_TO_RAD;
    private static final float KICK_SPEED = 0.26F;
    private static final float LEFT_SPEED = 1.13F;
    private static final float HEAD_SPEED = 0.07F;
    private static final float ARM_SPEED = 0.37F;
    private static final float GOLDEN_RATIO = 1.618034F;
    private static final float ENTITY_PHASE_TICKS = 7.0F;
    private static final float HEAD_SLOW_SHARE = 0.7F;
    private static final float HEAD_FAST_SHARE = 0.3F;
    private static final float KICK_MAIN = 0.55F;
    private static final float KICK_SECOND = 0.3F;
    private static final float KICK_THIRD = 0.15F;
    private static final float KICK_SECOND_SPEED = 1.7F;
    private static final float KICK_THIRD_SPEED = 3.1F;
    private static final float KICK_SECOND_PHASE = 1.0F;
    private static final float KICK_THIRD_PHASE = 2.0F;
    private static final float SPREAD_SPEED = 0.37F;
    private static final float SPREAD_PHASE = 0.8F;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private BurningStakePose() {
    }

    /**
     * Poses the parts of a model for an entity tied to a burning stake, after vanilla's {@code setupAnim}: the rest pose
     * with the head as vanilla turned it, the arms drawn back around the post, writhing while it burns.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick, for the writhing of a burning prisoner
     */
    public static void apply(EntityModel<?> model, LivingEntity entity, float partialTick) {
        if (!(entity.getVehicle() instanceof BurningStakeSeatEntity seat))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        ModelPart head = parts.head();
        float headX = head == null ? 0.0F : head.xRot;
        float headY = head == null ? 0.0F : head.yRot;

        parts.resetPose();

        if (head != null) {
            head.xRot = headX;
            head.yRot = headY;
        }

        turn(parts.rightArm(), ARM_BACK, 0.0F, -ARM_IN);
        turn(parts.leftArm(), ARM_BACK, 0.0F, ARM_IN);

        float agony = seat.getAgony(partialTick);

        if (agony > 0.0F)
            writhe(parts, entity.tickCount + partialTick + entity.getId() * GOLDEN_RATIO * ENTITY_PHASE_TICKS, seat.getStrength(entity, partialTick), agony);

        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Adds the agony of a burning prisoner to its pose: the head thrown back and shaking, thrown from side to side in
     * snaps and holding there, the tied arms pulling at the rope in turn, the legs drawn up and set down by turns, high one time and low
     * the next, never marching. The speeds are apart by the golden ratio, so the moves
     * never repeat in step.
     *
     * @param parts    the parts of the model
     * @param time     age of the entity in ticks with its own phase
     * @param strength strength of the prisoner, the share of health left ({@link
     *                 dev.artorias.obsidia.torture.entity.PrisonSeatEntity#getStrength}): every move grows with it and the
     *                 head sinks forwards as it runs out, like the struggle on the gallows
     * @param agony    how far the agony has set in ({@link BurningStakeSeatEntity#getAgony}); the head and the limbs pass by
     *                 it from the pose before into the writhing
     */
    private static void writhe(PrisonerParts parts, float time, float strength, float agony) {
        ModelPart head = parts.head();

        if (head != null) {
            float turn = snap(time * HEAD_SPEED) * HEAD_SLOW_SHARE + snap(time * HEAD_SPEED * GOLDEN_RATIO) * HEAD_FAST_SHARE;
            float shake = time * SHAKE_SPEED;

            head.xRot = Mth.lerp(agony, head.xRot, Mth.lerp(strength, HEAD_SLUMP, -HEAD_BACK) + strength * HEAD_SHAKE * Mth.sin(shake));
            head.yRot = Mth.lerp(agony, head.yRot, strength * (HEAD_TURN * turn + HEAD_SHAKE * Mth.sin(shake * GOLDEN_RATIO)));
            head.zRot = Mth.lerp(agony, head.zRot, -strength * HEAD_ROLL * turn);
        }

        float effort = agony * strength;

        float arm = time * ARM_SPEED;
        float pull = effort * ARM_PULL;
        float twist = effort * ARM_TWIST;

        turn(parts.rightArm(), pull * Mth.sin(arm), 0.0F, -twist * Mth.sin(arm * GOLDEN_RATIO));
        turn(parts.leftArm(), -pull * Mth.sin(arm), 0.0F, twist * Mth.cos(arm * GOLDEN_RATIO));

        float kick = time * KICK_SPEED;

        kick(parts.rightLeg(), kick, -effort);
        kick(parts.leftLeg(), kick * LEFT_SPEED + Mth.PI, effort);
        kick(parts.rightHindLeg(), kick + Mth.HALF_PI, -effort);
        kick(parts.leftHindLeg(), kick * LEFT_SPEED + Mth.PI + Mth.HALF_PI, effort);
    }

    /**
     * Turns a phase into a throw of the head: it holds on one side, then snaps over to the other, instead of rolling
     * round smoothly.
     *
     * @param phase the phase, in radians
     * @return from -1 to 1
     */
    private static float snap(float phase) {
        return Mth.clamp(SNAP * Mth.sin(phase), -1.0F, 1.0F);
    }

    /**
     * Moves a leg as a body trying to get its feet out of the flames: it is drawn up and set down again smoothly, high
     * one time and barely the next (three waves of its own speeds added, only the part over 0, eased in), swaying a
     * little all the time and slowly spreading and closing with the other leg. The left leg runs half a turn behind the
     * right one at a slightly different speed, so the legs mostly take turns without ever falling into a march.
     *
     * @param leg   the leg, or {@code null} if the model has none
     * @param phase phase of the leg, in radians
     * @param side  strength of the move, negative for a right leg (whose outward turn around Z is positive)
     */
    private static void kick(@Nullable ModelPart leg, float phase, float side) {
        float wave = KICK_MAIN * Mth.sin(phase) + KICK_SECOND * Mth.sin(phase * KICK_SECOND_SPEED + KICK_SECOND_PHASE)
                + KICK_THIRD * Mth.sin(phase * KICK_THIRD_SPEED + KICK_THIRD_PHASE);
        float up = Math.max(0.0F, wave);
        float strength = Math.abs(side);
        float spread = 0.5F + 0.5F * Mth.sin(phase * SPREAD_SPEED + SPREAD_PHASE);

        turn(leg, -strength * (KICK * up * Mth.sqrt(up) + LEG_SWAY * wave), 0.0F, -Math.signum(side) * strength * LEG_OUT * spread);
    }

    /**
     * Turns a part further from its pose: backwards for a positive X, outwards for a positive Z on the right.
     *
     * @param part the part, or {@code null} if the model has none
     * @param x    added turn around X, in radians
     * @param y    added turn around Y, in radians
     * @param z    added turn around Z, in radians
     */
    private static void turn(@Nullable ModelPart part, float x, float y, float z) {
        if (part == null)
            return;

        part.xRot += x;
        part.yRot += y;
        part.zRot += z;
    }

    /**
     * Gives the model its rest pose back after an entity tied to a burning stake was drawn with it.
     *
     * @param model  the model
     * @param entity the drawn entity
     */
    public static void restore(EntityModel<?> model, LivingEntity entity) {
        if (!BurningStakes.isHeld(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        parts.resetPose();
        PrisonerParts.copyToOuterParts(model);
    }
}
