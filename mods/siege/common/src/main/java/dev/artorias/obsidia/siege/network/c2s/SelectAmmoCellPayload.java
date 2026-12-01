package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner selects another ammo bar cell, and right after mounting a weapon.
 * The server resolves the cell to an inventory slot itself.
 *
 * @param cell selected ammo bar cell; validated by the server
 */
public record SelectAmmoCellPayload(int cell) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<SelectAmmoCellPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("select_ammo_cell"), SelectAmmoCellPayload::read);

    /**
     * Writes the payload: the selected cell.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.cell);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static SelectAmmoCellPayload read(FriendlyByteBuf buf) {
        return new SelectAmmoCellPayload(buf.readVarInt());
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
     * Passes the selection to the weapon the sender is riding. Runs on the server thread.
     *
     * @param payload received payload with the selected cell
     * @param player  player who sent the payload
     */
    public static void handle(SelectAmmoCellPayload payload, ServerPlayer player) {
        if (player.getVehicle() instanceof SiegeWeaponEntity weapon)
            weapon.selectAmmoCell(player, payload.cell());
    }
}
