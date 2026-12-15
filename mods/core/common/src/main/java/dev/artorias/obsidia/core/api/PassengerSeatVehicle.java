package dev.artorias.obsidia.core.api;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Entity with a seat for a passenger who does not control it, into which a player can put someone else. Lets a mod that
 * seats others (prisoners) use the vehicles of another mod without depending on it.
 */
public interface PassengerSeatVehicle {
    /**
     * Tells whether the vehicle has a passenger seat at all, taken or not. The same on both sides.
     *
     * @return {@code true} if it has one
     */
    boolean hasPassengerSeat();

    /**
     * Tells whether the passenger seat can be taken now. The same on both sides.
     *
     * @return {@code true} if it is free and ready
     */
    boolean isPassengerSeatFree();

    /**
     * Tells whether an entity sits in the passenger seat. The same on both sides.
     *
     * @param passenger the entity
     * @return {@code true} if it sits there
     */
    boolean isInPassengerSeat(Entity passenger);

    /**
     * Tells whether a click with an item on the vehicle is meant for the item (repairing), not for the seat.
     *
     * @param stack the clicking item
     * @return {@code true} if the item acts on the vehicle
     */
    boolean isUsedWith(ItemStack stack);

    /**
     * Puts an entity into the passenger seat if it is free, taking it off what it rides. Runs on the server.
     *
     * @param passenger the entity
     * @param player    player who puts it there
     * @return {@code true} if it sits there now
     */
    boolean seatPassenger(LivingEntity passenger, Player player);
}
