package dev.artorias.obsidia.core.api;

import net.minecraft.network.protocol.game.ClientboundSetPassengersPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Entity whose seat turns the view of a player who takes it. The first-person camera of that player moves there smoothly
 * instead of jumping.
 */
public interface EasedSeat {
    /**
     * Seat of a passenger whose camera is not eased.
     */
    int NO_EASED_SEAT = -1;

    /**
     * Returns the seat a passenger sits in; the camera is eased whenever it changes, also within one vehicle. Asked on the
     * client every frame.
     *
     * @param passenger the passenger
     * @return the number of the seat, not negative, or {@link #NO_EASED_SEAT}
     */
    int getEasedSeat(Entity passenger);

    /**
     * Tells a player that they ride a vehicle, ahead of the position and rotation vanilla sends when they get on. The
     * tracker sends it only at the end of the tick, and until then the client would draw frames from the new position
     * without knowing that it is a seat. Called on the server; does nothing for a player who is just joining, whose
     * client does not know the vehicle yet.
     *
     * @param vehicle the vehicle, already ridden by the player
     * @param player  the player
     * @return {@code true} if the player was told
     */
    static boolean announce(Entity vehicle, ServerPlayer player) {
        if (player.connection == null || player.tickCount == 0)
            return false;

        player.connection.send(new ClientboundSetPassengersPacket(vehicle));
        return true;
    }
}
