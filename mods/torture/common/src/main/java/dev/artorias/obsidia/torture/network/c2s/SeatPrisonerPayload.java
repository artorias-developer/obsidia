package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Seats;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Yes of a captor asked whether to put the led prisoner into the passenger seat of a vehicle.
 *
 * @param vehicleId entity id of the clicked vehicle
 */
public record SeatPrisonerPayload(int vehicleId) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<SeatPrisonerPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("seat_prisoner"));
    /**
     * Codec of the payload: the entity id.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, SeatPrisonerPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SeatPrisonerPayload::vehicleId,
            SeatPrisonerPayload::new
    );

    private static final double REACH_MARGIN = 1.0;

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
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

        if (prisoner == null || vehicle == null || player.isSpectator() || !player.canInteractWithEntity(vehicle, REACH_MARGIN))
            return;

        if (Seats.seat(player, vehicle, prisoner))
            player.swing(InteractionHand.MAIN_HAND, true);
    }
}
