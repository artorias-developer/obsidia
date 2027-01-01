package dev.artorias.obsidia.torture.client.render.entity;

import dev.artorias.obsidia.core.api.Easing;
import dev.artorias.obsidia.torture.block.entity.GallowsBlockEntity;
import dev.artorias.obsidia.torture.entity.BurningStakeSeatEntity;
import dev.artorias.obsidia.torture.entity.CageSeatEntity;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import dev.artorias.obsidia.torture.entity.IronMaidenSeatEntity;
import dev.artorias.obsidia.torture.entity.PillorySeatEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Flinch of a prisoner held by a cage, a pillory, a guillotine, a gallows, a burning stake or an iron maiden when it is hurt: added over its pose for as
 * long as vanilla shows the hurt (red flash, {@link LivingEntity#hurtTime}), a jerk at the hit: the head first, thrown away from where the hit came from (the source
 * position vanilla sends every client with the hurt: sideways by the side of the hit, back from a hit in front,
 * forwards from one behind; to the side of the kicking leg when the hurt has no position) and easing back, the near arm and the legs a moment later, the
 * far arm later and weaker, the limbs rising fast, recoiling past the rest and settling by the end of the hurt. Each device moves the parts its prisoner can move: in the pillory the head jerks up and a leg kicks
 * back, on the guillotine a leg kicks up off the bench and the arms twitch, on the stool of the gallows the arms jerk up
 * and a leg kicks back (a hanged body only struggles, {@link GallowsPose}), at the burning stake the head jerks up and a leg kicks back like on the stool, the
 * arms tied in the rope stay (moving them threw the rope around them back), but not at the hits of the fire (it writhes, {@link BurningStakePose}), in the iron maiden the same with a smaller nod, the arms under the straps, in the cage the head ducks and the arms come up to cover it. Derived from vanilla's synced hurt alone, nothing more is
 * stored or sent; the kicking leg comes from the entity id, so every client shows the same. An entity that is not hurt
 * costs a field read.
 */
public final class HurtPose {
    private static final Flinch PILLORY = new Flinch(-14.0F, 10.0F, 0.0F, 0.0F, 28.0F, -8.0F, 0.0F);
    private static final Flinch GUILLOTINE = new Flinch(-10.0F, 14.0F, 15.0F, 0.0F, 30.0F, 10.0F, 0.0F);
    private static final Flinch GALLOWS = new Flinch(-10.0F, 12.0F, -25.0F, 12.0F, 20.0F, -6.0F, -12.0F);
    private static final Flinch BURNING_STAKE = new Flinch(-10.0F, 12.0F, 0.0F, 0.0F, 20.0F, -6.0F, 0.0F);
    private static final Flinch IRON_MAIDEN = new Flinch(-4.0F, 10.0F, 0.0F, 0.0F, 20.0F, -6.0F, 0.0F);
    private static final Flinch CAGE = new Flinch(18.0F, 12.0F, -60.0F, -15.0F, 12.0F, -6.0F, -20.0F);
    private static final float RISE = 0.12F;
    private static final float BOUNCES = 1.5F;
    private static final float HEAD_BOUNCES = 0.5F;
    private static final float ARM_DELAY = 0.06F;
    private static final float LEG_DELAY = 0.1F;
    private static final float OTHER_SIDE = 0.6F;
    private static final float HEAD_PUSH = 12.0F;
    private static final double MIN_DISTANCE = 1.0E-4;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private HurtPose() {
    }

    /**
     * Adds the flinch to the pose of a hurt held entity, after vanilla and the pose of its device posed the model.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     */
    public static void apply(EntityModel<?> model, LivingEntity entity, float partialTick) {
        move(model, entity, partialTick, 1.0F);
    }

    /**
     * Takes the flinch off the model of a caged entity after it was drawn: vanilla does not pose every part again (the
     * crossed arms of villagers). The other devices give their model the rest pose back by themselves.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick, the same as when it was added
     */
    public static void restore(EntityModel<?> model, LivingEntity entity, float partialTick) {
        if (entity.getVehicle() instanceof CageSeatEntity)
            move(model, entity, partialTick, -1.0F);
    }

    /**
     * Moves the parts of a hurt held entity by its flinch, which fades out as an entity on a gallows starts to hang.
     *
     * @param model       the model
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     * @param sign        1 to add the flinch, -1 to take it off
     */
    private static void move(EntityModel<?> model, LivingEntity entity, float partialTick, float sign) {
        if (entity.hurtTime <= 0 || entity.hurtDuration <= 0)
            return;

        Flinch flinch = getFlinch(entity.getVehicle());

        if (flinch == null || flinch == BURNING_STAKE && isBurnt(entity))
            return;

        if (entity.getVehicle() instanceof GallowsSeatEntity seat && seat.getPrison() instanceof GallowsBlockEntity gallows)
            sign *= gallows.getStanding(partialTick);

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null || sign == 0.0F)
            return;

        flinch(parts, flinch, entity, partialTick, sign);
        PrisonerParts.copyToOuterParts(model);
    }

    /**
     * Turns the parts of a hurt entity by its flinch.
     *
     * @param parts       the parts of the model
     * @param flinch      the turns of the device
     * @param entity      the drawn entity
     * @param partialTick fraction of the current tick
     * @param sign        share of the flinch, negative to take it off
     */
    private static void flinch(PrisonerParts parts, Flinch flinch, LivingEntity entity, float partialTick, float sign) {
        float time = 1.0F - Mth.clamp((entity.hurtTime - partialTick) / entity.hurtDuration, 0.0F, 1.0F);
        boolean right = (entity.getId() & 1) == 0;
        float side = right ? 1.0F : -1.0F;
        float head = sign * curve(time, HEAD_BOUNCES) * Mth.DEG_TO_RAD;
        float arms = sign * curve(time - ARM_DELAY, BOUNCES) * Mth.DEG_TO_RAD;
        float otherArm = sign * curve(time - 2.0F * ARM_DELAY, BOUNCES) * OTHER_SIDE * Mth.DEG_TO_RAD;
        float legs = sign * curve(time - LEG_DELAY, BOUNCES) * Mth.DEG_TO_RAD;
        float firstArm = right ? arms : otherArm;
        float secondArm = right ? otherArm : arms;

        float pushRight = side;
        float pushFront = 0.0F;
        DamageSource source = entity.getLastDamageSource();
        Vec3 from = source == null ? null : source.getSourcePosition();

        if (from != null) {
            double dx = from.x - entity.getX();
            double dz = from.z - entity.getZ();
            double length = Math.sqrt(dx * dx + dz * dz);

            if (length > MIN_DISTANCE) {
                float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
                float sin = Mth.sin(yaw);
                float cos = Mth.cos(yaw);

                pushRight = (float) ((-dx * cos - dz * sin) / length);
                pushFront = (float) ((-dx * sin + dz * cos) / length);
            }
        }

        turn(parts.head(), (flinch.headX() - pushFront * HEAD_PUSH) * head, 0.0F, pushRight * flinch.headToss() * head);
        turn(parts.rightArm(), flinch.armX() * firstArm, 0.0F, flinch.armOut() * firstArm);
        turn(parts.leftArm(), flinch.armX() * secondArm, 0.0F, -flinch.armOut() * secondArm);
        turn(parts.rightLeg(), (right ? flinch.kickLeg() : flinch.otherLeg()) * legs, 0.0F, 0.0F);
        turn(parts.leftLeg(), (right ? flinch.otherLeg() : flinch.kickLeg()) * legs, 0.0F, 0.0F);
        turn(parts.rightHindLeg(), (right ? flinch.otherLeg() : flinch.kickLeg()) * legs, 0.0F, 0.0F);
        turn(parts.leftHindLeg(), (right ? flinch.kickLeg() : flinch.otherLeg()) * legs, 0.0F, 0.0F);
        turn(parts.crossedArms(), flinch.crossedArms() * arms, 0.0F, 0.0F);
    }

    /**
     * Returns how far the parts are thrown at a moment of the hurt: a quick rise to the full jerk over {@link #RISE} of
     * it, then half swings that die away by the end: {@link #BOUNCES} for the limbs, a recoil past the rest and back;
     * {@link #HEAD_BOUNCES} for the head, which only eases back, since a trembling head looked odd.
     *
     * @param time    share of the hurt gone, 0 at the hit and 1 at its end; before 0 nothing moves yet
     * @param bounces half swings after the rise
     * @return the share of the greatest turns, about -0.4 to 1
     */
    private static float curve(float time, float bounces) {
        if (time <= 0.0F || time >= 1.0F)
            return 0.0F;

        if (time < RISE) {
            return Easing.smooth(time / RISE);
        }

        float after = (time - RISE) / (1.0F - RISE);
        float fade = 1.0F - after;

        return fade * fade * Mth.cos(after * bounces * Mth.PI);
    }

    /**
     * Returns the flinch of the device a seat belongs to.
     *
     * @param vehicle the entity the drawn entity rides, or {@code null}
     * @return the flinch, or {@code null} if it is no seat of a device
     */
    private static @Nullable Flinch getFlinch(@Nullable Entity vehicle) {
        if (vehicle instanceof PillorySeatEntity)
            return PILLORY;

        if (vehicle instanceof GuillotineSeatEntity)
            return GUILLOTINE;

        if (vehicle instanceof GallowsSeatEntity)
            return GALLOWS;

        if (vehicle instanceof BurningStakeSeatEntity)
            return BURNING_STAKE;

        if (vehicle instanceof IronMaidenSeatEntity)
            return IRON_MAIDEN;

        return vehicle instanceof CageSeatEntity ? CAGE : null;
    }

    /**
     * Tells whether the last hurt of an entity came from fire, as vanilla tells every client with the hurt: a prisoner
     * burning at the stake writhes instead ({@link BurningStakePose}) and does not flinch at every hit of the fire.
     *
     * @param entity the entity
     * @return {@code true} if fire hurt it last
     */
    private static boolean isBurnt(LivingEntity entity) {
        DamageSource source = entity.getLastDamageSource();

        return source != null && source.is(DamageTypeTags.IS_FIRE);
    }

    /**
     * Turns a part further from its pose.
     *
     * @param part the part, or {@code null} if the model has none
     * @param x    added turn around X, in radians (forwards when negative)
     * @param y    added turn around Y
     * @param z    added turn around Z (outwards when positive on the right)
     */
    private static void turn(@Nullable ModelPart part, float x, float y, float z) {
        if (part == null)
            return;

        part.xRot += x;
        part.yRot += y;
        part.zRot += z;
    }

    /**
     * Greatest turns of the parts at the hit, in degrees: forwards when negative around X; the arm and the legs follow
     * the head a moment later, the arm on the far side later and weaker.
     *
     * @param headX       nod of the head
     * @param headToss    toss of the head away from the side of the hit
     * @param armX        swing of both arms
     * @param armOut      spread of the arms, inwards when negative
     * @param kickLeg     swing of the kicking leg
     * @param otherLeg    swing of the other leg
     * @param crossedArms swing of crossed arms (villagers, illagers)
     */
    private record Flinch(float headX, float headToss, float armX, float armOut, float kickLeg, float otherLeg, float crossedArms) {
    }
}
