package dev.artorias.obsidia.torture.client.render.entity;

import dev.artorias.obsidia.torture.capture.Gallows;
import dev.artorias.obsidia.torture.entity.CageSeatEntity;
import dev.artorias.obsidia.torture.entity.GallowsSeatEntity;
import dev.artorias.obsidia.torture.entity.GuillotineSeatEntity;
import dev.artorias.obsidia.torture.entity.PillorySeatEntity;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Flinch of a prisoner held by a cage, a pillory, a guillotine or a gallows when it is hurt: added over its pose for as
 * long as vanilla shows the hurt (red flash, {@link LivingEntity#hurtTime}), a jerk at the hit that eases off. Each device moves the parts its prisoner can move: in the pillory the head jerks up and a leg kicks
 * back, on the guillotine a leg kicks up off the bench and the arms twitch, on the stool of the gallows the arms jerk up
 * and a leg kicks back (a hanged body only struggles, {@link GallowsPose}), in the cage the head ducks and the arms come up to cover it. Derived from vanilla's synced hurt alone, nothing more is
 * stored or sent; the kicking leg comes from the entity id, so every client shows the same. An entity that is not hurt
 * costs a field read.
 */
public final class HurtPose {
    private static final Flinch PILLORY = new Flinch(-14.0F, 0.0F, 0.0F, 28.0F, -8.0F, 0.0F);
    private static final Flinch GUILLOTINE = new Flinch(-10.0F, 15.0F, 0.0F, 30.0F, 10.0F, 0.0F);
    private static final Flinch GALLOWS = new Flinch(-8.0F, -25.0F, 12.0F, 20.0F, 0.0F, -12.0F);
    private static final Flinch CAGE = new Flinch(18.0F, -60.0F, -15.0F, 12.0F, -6.0F, -20.0F);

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
     * Moves the parts of a hurt held entity by its flinch.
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

        if (flinch == null || flinch == GALLOWS && Gallows.isHanged(entity))
            return;

        PrisonerParts parts = PrisonerParts.of(model);

        if (parts == null)
            return;

        float left = Mth.clamp((entity.hurtTime - partialTick) / entity.hurtDuration, 0.0F, 1.0F);
        float jerk = sign * left * left * Mth.DEG_TO_RAD;
        boolean right = (entity.getId() & 1) == 0;

        turn(parts.head(), flinch.headX() * jerk, 0.0F, 0.0F);
        turn(parts.rightArm(), flinch.armX() * jerk, 0.0F, flinch.armOut() * jerk);
        turn(parts.leftArm(), flinch.armX() * jerk, 0.0F, -flinch.armOut() * jerk);
        turn(parts.rightLeg(), (right ? flinch.kickLeg() : flinch.otherLeg()) * jerk, 0.0F, 0.0F);
        turn(parts.leftLeg(), (right ? flinch.otherLeg() : flinch.kickLeg()) * jerk, 0.0F, 0.0F);
        turn(parts.rightHindLeg(), (right ? flinch.otherLeg() : flinch.kickLeg()) * jerk, 0.0F, 0.0F);
        turn(parts.leftHindLeg(), (right ? flinch.kickLeg() : flinch.otherLeg()) * jerk, 0.0F, 0.0F);
        turn(parts.crossedArms(), flinch.crossedArms() * jerk, 0.0F, 0.0F);
        PrisonerParts.copyToOuterParts(model);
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

        return vehicle instanceof CageSeatEntity ? CAGE : null;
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
     * Greatest turns of the parts at the hit, in degrees: forwards when negative around X.
     *
     * @param headX       nod of the head
     * @param armX        swing of both arms
     * @param armOut      spread of the arms, inwards when negative
     * @param kickLeg     swing of the kicking leg
     * @param otherLeg    swing of the other leg
     * @param crossedArms swing of crossed arms (villagers, illagers)
     */
    private record Flinch(float headX, float armX, float armOut, float kickLeg, float otherLeg, float crossedArms) {
    }
}
