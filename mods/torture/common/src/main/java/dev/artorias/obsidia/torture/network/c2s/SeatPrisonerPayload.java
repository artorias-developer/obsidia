package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Seats;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Yes of a captor asked whether to put the led prisoner into the passenger seat of a vehicle.
 *
 * @param vehicleId entity id of the clicked vehicle
 */
public record SeatPrisonerPayload(int vehicleId) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<SeatPrisonerPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("seat_prisoner"),
            buf -> new SeatPrisonerPayload(buf.readVarInt()));

    private static final double REACH_MARGIN = 1.0;

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public PayloadType<?> type() {
        return TYPE;
    }

    /**
     * Writes the data of the payload.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.vehicleId);
    }

    /**
     * Seats the prisoner the sender leads, checking everything again: the sender still leads one and the vehicle is in
     * reach with a free passenger seat. Runs on the server thread; a repeated packet finds no led prisoner and does
     * nothing.
     *
     * @param payload received payload with the vehicle
     * @param player  player who sent the payload
     */
    public static void handle(SeatPrisonerPayload payload, ServerPlayer player) {
        LivingEntity prisoner = Leading.getPrisoner(player);
        Entity vehicle = player.level().getEntity(payload.vehicleId());

        if (prisoner == null || vehicle == null || player.isSpectator() || !PlayerReach.canReachEntity(player, vehicle, REACH_MARGIN))
            return;

        if (Seats.seat(player, vehicle, prisoner))
            player.swing(InteractionHand.MAIN_HAND, true);
    }
}
