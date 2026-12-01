package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server packet sent when a passenger of a siege weapon presses a seat key to move to another seat.
 *
 * @param seat seat the passenger wants to move to; validated by the server
 */
public record SwitchSeatPayload(int seat) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<SwitchSeatPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("switch_seat"));
    /**
     * Codec of the payload: the wanted seat.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, SwitchSeatPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SwitchSeatPayload::seat,
            SwitchSeatPayload::new
    );

    /**
     * Identifies this payload for Fabric networking.
     *
     * @return {@link #TYPE}
     */
    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    /**
     * Passes the wanted seat to the weapon the sender is riding, which checks it. Fabric runs this on the server
     * thread.
     *
     * @param payload received payload with the wanted seat
     * @param context Fabric networking context giving the sending player
     */
    public static void handle(SwitchSeatPayload payload, ServerPlayNetworking.Context context) {
        if (context.player().getVehicle() instanceof SiegeWeaponEntity weapon)
            weapon.switchSeat(context.player(), payload.seat());
    }
}
