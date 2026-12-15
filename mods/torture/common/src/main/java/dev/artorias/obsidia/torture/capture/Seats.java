package dev.artorias.obsidia.torture.capture;

import dev.artorias.obsidia.core.api.LockedPassengers;
import dev.artorias.obsidia.core.api.PassengerSeatVehicle;
import dev.artorias.obsidia.torture.mixin.EntityInvoker;
import java.util.function.IntConsumer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.camel.Camel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Prisoners in vehicles: a captor leading a prisoner who clicks a vehicle with a passenger seat (a boat, a minecart, a
 * camel, a {@link PassengerSeatVehicle} of another mod such as a siege weapon) is asked whether to seat the prisoner there.
 * A seated prisoner cannot get off ({@link LockedPassengers}) nor control the vehicle, and any player takes it out with a
 * click on it ({@link Leading#toggle}). All of it is told from who rides what and the shackles, so nothing more is
 * stored or synced.
 */
public final class Seats {
    private static final int CAMEL_SEATS = 2;

    private static IntConsumer seatQuestion = vehicleId -> {
    };

    /**
     * Prevents instantiation; the class only holds static rules.
     */
    private Seats() {
    }

    /**
     * Locks seated prisoners on their vehicles. Called once by the common initializer.
     */
    public static void init() {
        LockedPassengers.register(Seats::isSeated);
    }

    /**
     * Sets what asks the captor whether to seat the prisoner. Called by the client initializer, because common code
     * cannot reference client screens; on a dedicated server nothing is set.
     *
     * @param question opens the question on the client, given the entity id of the clicked vehicle
     */
    public static void setSeatQuestion(IntConsumer question) {
        seatQuestion = question;
    }

    /**
     * Tells whether a passenger is a shackled entity in a seat for prisoners of its vehicle. Told from synced state on
     * every side.
     *
     * @param passenger the passenger
     * @param vehicle   the entity it rides
     * @return {@code true} for a seated prisoner
     */
    public static boolean isSeated(Entity passenger, Entity vehicle) {
        if (!(passenger instanceof LivingEntity prisoner) || !hasSeat(vehicle) || !Shackles.isShackled(prisoner))
            return false;

        return !(vehicle instanceof PassengerSeatVehicle seats) || seats.isInPassengerSeat(passenger);
    }

    /**
     * Tells whether a vehicle has a passenger seat, taken or not. The only seat of a boat with a chest is its rower's.
     *
     * @param vehicle the vehicle
     * @return {@code true} if a prisoner can ride it
     */
    private static boolean hasSeat(Entity vehicle) {
        if (vehicle instanceof PassengerSeatVehicle seats)
            return seats.hasPassengerSeat();

        return vehicle instanceof Boat && !(vehicle instanceof ChestBoat) || vehicle instanceof Minecart || vehicle instanceof Camel;
    }

    /**
     * Tells whether a prisoner can take a seat of a vehicle now.
     *
     * @param vehicle  a vehicle with a passenger seat
     * @param prisoner the prisoner
     * @return {@code true} if a seat is free
     */
    private static boolean isSeatFree(Entity vehicle, LivingEntity prisoner) {
        if (!vehicle.isAlive())
            return false;

        if (vehicle instanceof PassengerSeatVehicle seats)
            return seats.isPassengerSeatFree();

        if (vehicle instanceof Camel camel && (camel.isBaby() || camel.getPassengers().size() >= CAMEL_SEATS))
            return false;

        return ((EntityInvoker) vehicle).obsidia$canAddPassenger(prisoner);
    }

    /**
     * Tells whether a click on a vehicle is meant for the item in the hand: a lead, anything on a camel (food, a
     * saddle), an item the vehicle itself is used with.
     *
     * @param vehicle the vehicle
     * @param stack   item in the hand
     * @return {@code true} if the item goes first
     */
    private static boolean isItemClick(Entity vehicle, ItemStack stack) {
        if (stack.isEmpty())
            return false;

        return stack.is(Items.LEAD) || vehicle instanceof Camel || vehicle instanceof PassengerSeatVehicle seats && seats.isUsedWith(stack);
    }

    /**
     * Handles a captor's click on an entity other than the led prisoner. On a vehicle with a passenger seat the client
     * asks whether to seat the prisoner ({@code SeatPrisonerPayload} carries the yes) and the server waits for it; with
     * no seat free the server tells the captor. A sneaking captor, or one whose item is meant for the vehicle, uses it as
     * usual.
     *
     * @param captor   the captor
     * @param hand     hand of the click
     * @param vehicle  the clicked entity
     * @param prisoner the led prisoner
     * @return passed if the click is not about a seat, failure on the server if no seat is free, otherwise consumed
     */
    static InteractionResult onVehicleClick(Player captor, InteractionHand hand, Entity vehicle, LivingEntity prisoner) {
        if (!hasSeat(vehicle) || captor.isSecondaryUseActive() || isItemClick(vehicle, captor.getItemInHand(hand)))
            return InteractionResult.PASS;

        boolean free = isSeatFree(vehicle, prisoner);

        if (captor.level().isClientSide) {
            if (free)
                seatQuestion.accept(vehicle.getId());

            return InteractionResult.CONSUME;
        }

        return free ? InteractionResult.CONSUME : Shackles.fail(captor, "no_seat");
    }

    /**
     * Seats the led prisoner in a vehicle on the server, letting go of it; tells the captor when no seat is free any
     * more.
     *
     * @param captor   the captor
     * @param vehicle  the vehicle
     * @param prisoner the led prisoner
     * @return {@code true} if the prisoner sits in the vehicle now
     */
    public static boolean seat(Player captor, Entity vehicle, LivingEntity prisoner) {
        if (!hasSeat(vehicle))
            return false;

        boolean seated = isSeatFree(vehicle, prisoner) && (vehicle instanceof PassengerSeatVehicle seats
                ? seats.seatPassenger(prisoner, captor) : prisoner.startRiding(vehicle, true));

        if (!seated)
            Shackles.fail(captor, "no_seat");

        return seated;
    }
}
