package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when a passenger of a siege weapon presses a seat key to move to another seat.
 *
 * @param seat seat the passenger wants to move to; validated by the server
 */
public record SwitchSeatPayload(int seat) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<SwitchSeatPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("switch_seat"), SwitchSeatPayload::read);

    /**
     * Writes the payload: the target seat.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.seat);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static SwitchSeatPayload read(FriendlyByteBuf buf) {
        return new SwitchSeatPayload(buf.readVarInt());
    }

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
     * Passes the wanted seat to the weapon the sender is riding, which checks it. Runs on the server thread.
     *
     * @param payload received payload with the wanted seat
     * @param player  player who sent the payload
     */
    public static void handle(SwitchSeatPayload payload, ServerPlayer player) {
        if (player.getVehicle() instanceof SiegeWeaponEntity weapon)
            weapon.switchSeat(player, payload.seat());
    }
}
