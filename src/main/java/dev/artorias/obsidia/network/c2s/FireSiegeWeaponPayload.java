package dev.artorias.obsidia.network.c2s;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record FireSiegeWeaponPayload() implements CustomPacketPayload {
	public static final FireSiegeWeaponPayload INSTANCE = new FireSiegeWeaponPayload();
	public static final Type<FireSiegeWeaponPayload> TYPE = new Type<>(Obsidia.id("fire_siege_weapon"));
	public static final StreamCodec<RegistryFriendlyByteBuf, FireSiegeWeaponPayload> CODEC = StreamCodec.unit(INSTANCE);

	/**
	 * Sent by the client when the gunner presses the fire key while mounted on a siege weapon.
	 */
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * Fires the weapon the sender is riding. Fabric runs this on the server thread.
	 */
	public static void handle(FireSiegeWeaponPayload payload, ServerPlayNetworking.Context context) {
		if (context.player().getVehicle() instanceof SiegeWeaponEntity weapon)
			weapon.tryFire(context.player());
	}
}
