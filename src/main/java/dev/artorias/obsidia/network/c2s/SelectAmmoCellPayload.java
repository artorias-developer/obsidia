package dev.artorias.obsidia.network.c2s;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record SelectAmmoCellPayload(int cell) implements CustomPacketPayload {
	public static final Type<SelectAmmoCellPayload> TYPE = new Type<>(Obsidia.id("select_ammo_cell"));
	public static final StreamCodec<RegistryFriendlyByteBuf, SelectAmmoCellPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, SelectAmmoCellPayload::cell,
			SelectAmmoCellPayload::new
	);

	/**
	 * Sent by the client when the gunner selects another ammo bar cell, and right after mounting a weapon.
	 * The server resolves the cell to an inventory slot itself.
	 */
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * Passes the selection to the weapon the sender is riding. Fabric runs this on the server thread.
	 */
	public static void handle(SelectAmmoCellPayload payload, ServerPlayNetworking.Context context) {
		if (context.player().getVehicle() instanceof SiegeWeaponEntity weapon)
			weapon.selectAmmoCell(context.player(), payload.cell());
	}
}
