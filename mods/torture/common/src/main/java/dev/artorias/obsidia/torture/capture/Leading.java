package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.LockedPassengers;
import dev.artorias.obsidia.core.api.PassengerSeatVehicle;
import dev.artorias.obsidia.torture.entity.PrisonSeatEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Leading a prisoner: any player's right click on a shackled prisoner makes the prisoner a passenger of that player
 * (the captor), standing {@link #LEAD_DISTANCE} in front of them, slightly to the right, and facing the same way, as if
 * pushed ahead with the right hand; only the prisoner's head turns, up to {@link #MAX_HEAD_TURN}. Another click, on
 * the prisoner or on nothing that uses it, lets go.
 * Nothing is stored or synced besides vanilla's passenger list and the worn shackles, so every
 * client derives the pose (the prisoner walking, the captor's right arm reaching forward) from them, also a client that comes
 * into range later, and nothing survives leaving the game: the prisoner is let go when either of them leaves or dies.
 * A led prisoner cannot get off by sneaking ({@link LockedPassengers}).
 */
public final class Leading {
    /**
     * Distance from the captor to the led prisoner, in blocks.
     */
    public static final double LEAD_DISTANCE = 0.8;
    /**
     * Shift of the led prisoner to the captor's right, as a part of the prisoner's width.
     */
    public static final double LEAD_SIDE = 0.9;
    /**
     * Largest turn of a led prisoner's head away from its body, in degrees: how far vanilla lets a player look aside
     * before the body follows.
     */
    public static final float MAX_HEAD_TURN = 50.0F;

    private static final float LEAD_PITCH = 1.0F;
    private static final float LET_GO_PITCH = 0.8F;

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Leading() {
    }

    /**
     * Locks led prisoners on their captors. Called once by the common initializer.
     */
    public static void init() {
        LockedPassengers.register(Leading::isLedBy);
    }

    /**
     * Tells whether a passenger is a prisoner led by its vehicle: a shackled living entity riding a player. Players
     * carry no other passengers in vanilla, so the shackles alone tell it on every side.
     *
     * @param passenger the passenger
     * @param vehicle   the entity it rides
     * @return {@code true} for a led prisoner
     */
    public static boolean isLedBy(Entity passenger, Entity vehicle) {
        return vehicle instanceof Player && passenger instanceof LivingEntity prisoner && Shackles.isShackled(prisoner);
    }

    /**
     * Checks whether an entity is a prisoner led by the entity it rides.
     *
     * @param entity the entity
     * @return {@code true} while a captor leads it
     */
    public static boolean isLed(Entity entity) {
        Entity vehicle = entity.getVehicle();

        return vehicle != null && isLedBy(entity, vehicle);
    }

    /**
     * Returns the prisoner a player leads.
     *
     * @param captor the player
     * @return the led prisoner, or {@code null} if the player leads nobody
     */
    public static @Nullable LivingEntity getPrisoner(Player captor) {
        Entity passenger = captor.getFirstPassenger();

        return passenger instanceof LivingEntity prisoner && Shackles.isShackled(prisoner) ? prisoner : null;
    }

    /**
     * Starts or stops leading a clicked prisoner. Runs on the server; nobody can take a prisoner another player leads,
     * one in a vehicle is taken out of it ({@link Seats}), also off the seat of a pillory or a guillotine unless that is locked ({@link Prisons}). Everyone near hears its chain, unless
     * the seat it is taken from sounds itself. A player who rides or carries something else cannot start.
     *
     * @param captor   the captor
     * @param hand     hand of the click
     * @param prisoner the clicked prisoner
     * @return success, or failure with a message to the captor if leading cannot start
     */
    static InteractionResult toggle(Player captor, InteractionHand hand, LivingEntity prisoner) {
        if (prisoner.getVehicle() == captor) {
            prisoner.stopRiding();
            Shackles.playAt(prisoner, SoundEvents.CHAIN_STEP, LET_GO_PITCH);
        } else {
            Entity vehicle = prisoner.getVehicle();

            if (vehicle instanceof Player)
                return Shackles.fail(captor, "already_led");

            String locked = Prisons.getLockedMessage(vehicle);

            if (locked != null)
                return Shackles.fail(captor, locked);

            if (captor.isPassenger() || captor.isVehicle() || !prisoner.startRiding(captor, true))
                return Shackles.fail(captor, "cannot_lead");

            if (!(vehicle instanceof PrisonSeatEntity) && !(vehicle instanceof PassengerSeatVehicle))
                Shackles.playAt(prisoner, SoundEvents.CHAIN_STEP, LEAD_PITCH);
        }

        captor.swing(hand, true);
        return InteractionResult.SUCCESS;
    }

    /**
     * Returns the way a captor leads: on a client the way the captor's body faces, so the prisoner follows the drawn
     * body and stays in place while only the captor's head turns. The server does not turn the bodies of walking
     * players as clients do, so there it is the captor's view, which the body follows on clients when walking.
     *
     * @param captor the captor
     * @return the yaw in degrees
     */
    public static float getLeadYaw(Entity captor) {
        return captor.level().isClientSide && captor instanceof LivingEntity living ? living.yBodyRot : captor.getYRot();
    }

    /**
     * Returns where a led prisoner stands: {@link #LEAD_DISTANCE} in front of the captor's body ({@link #getLeadYaw}) and
     * {@link #LEAD_SIDE} of its width to the right, on the captor's level. Where blocks are in the way (a narrow
     * passage) it stands straight ahead, and where that is blocked too inside the captor, so it is never pushed into a
     * wall. Every side computes it each tick from the captor's position and rotation and the
     * blocks, so no position is sent for the prisoner.
     *
     * @param captor   the captor
     * @param prisoner the prisoner
     * @return the position of the prisoner's feet
     */
    public static Vec3 getLedPosition(Entity captor, Entity prisoner) {
        float yaw = getLeadYaw(captor) * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw);
        double cos = Mth.cos(yaw);
        double side = prisoner.getBbWidth() * LEAD_SIDE;
        Vec3 ahead = new Vec3(captor.getX() - sin * LEAD_DISTANCE, captor.getY(), captor.getZ() + cos * LEAD_DISTANCE);
        Vec3 right = ahead.add(-cos * side, 0.0, -sin * side);

        if (fits(captor, prisoner, right))
            return right;

        return fits(captor, prisoner, ahead) ? ahead : captor.position();
    }

    /**
     * Tells whether no block is in the way of a led prisoner at a place.
     *
     * @param captor   the captor
     * @param prisoner the prisoner
     * @param position position of the prisoner's feet
     * @return {@code true} if the prisoner fits there
     */
    private static boolean fits(Entity captor, Entity prisoner, Vec3 position) {
        AABB box = prisoner.getDimensions(prisoner.getPose()).makeBoundingBox(position);

        for (VoxelShape shape : captor.level().getBlockCollisions(prisoner, box)) {
            if (!shape.isEmpty())
                return false;
        }

        return true;
    }

    /**
     * Limits the turn of a led prisoner's head to {@link #MAX_HEAD_TURN}.
     *
     * @param turn angle from the body to the head, in degrees
     * @return the nearest allowed angle
     */
    public static float limitHeadTurn(float turn) {
        return Mth.clamp(Mth.wrapDegrees(turn), -MAX_HEAD_TURN, MAX_HEAD_TURN);
    }

    /**
     * Lets go of the prisoner a dying or leaving player leads, and lets a led prisoner who dies or leaves go. Vanilla
     * would otherwise save a leaving player together with the passenger, or with the captor they ride, and remove the
     * other one from the world.
     *
     * @param entity the entity that dies or leaves
     */
    public static void letGo(Entity entity) {
        if (entity.getVehicle() != null && isLedBy(entity, entity.getVehicle()))
            entity.stopRiding();

        if (entity instanceof Player captor) {
            LivingEntity prisoner = getPrisoner(captor);

            if (prisoner != null)
                prisoner.stopRiding();
        }
    }

    /**
     * Lets go before vanilla saves and removes a leaving player. Called by the torture mixin at the head of
     * {@code PlayerList.remove}.
     *
     * @param player the leaving player
     */
    public static void onLeave(ServerPlayer player) {
        letGo(player);
    }
}
