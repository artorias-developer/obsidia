package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner selects another ammo bar cell, and right after mounting a weapon.
 * The server resolves the cell to an inventory slot itself.
 *
 * @param cell selected ammo bar cell; validated by the server
 */
public record SelectAmmoCellPayload(int cell) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<SelectAmmoCellPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("select_ammo_cell"));
    /**
     * Codec of the payload: the selected cell.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, SelectAmmoCellPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SelectAmmoCellPayload::cell,
            SelectAmmoCellPayload::new
    );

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
