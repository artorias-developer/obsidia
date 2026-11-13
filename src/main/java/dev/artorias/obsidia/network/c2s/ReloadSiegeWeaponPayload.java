package dev.artorias.obsidia.network.c2s;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record ReloadSiegeWeaponPayload() implements CustomPacketPayload {
	public static final ReloadSiegeWeaponPayload INSTANCE = new ReloadSiegeWeaponPayload();
	public static final Type<ReloadSiegeWeaponPayload> TYPE = new Type<>(Obsidia.id("reload_siege_weapon"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ReloadSiegeWeaponPayload> CODEC = StreamCodec.unit(INSTANCE);

	/**
	 * Sent by the client when the gunner presses the reload key.
	 */
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * Starts drawing the weapon the sender is riding. Fabric runs this on the server thread.
	 */
	public static void handle(ReloadSiegeWeaponPayload payload, ServerPlayNetworking.Context context) {
		if (context.player().getVehicle() instanceof SiegeWeaponEntity weapon)
			weapon.tryReload(context.player());
	}
}
