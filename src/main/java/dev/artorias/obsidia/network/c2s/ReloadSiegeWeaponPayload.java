package dev.artorias.obsidia.network.c2s;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server packet sent when the gunner presses the reload key. Carries no data.
 */
public record ReloadSiegeWeaponPayload() implements CustomPacketPayload {
	public static final ReloadSiegeWeaponPayload INSTANCE = new ReloadSiegeWeaponPayload();
	public static final Type<ReloadSiegeWeaponPayload> TYPE = new Type<>(Obsidia.id("reload_siege_weapon"));
	public static final StreamCodec<RegistryFriendlyByteBuf, ReloadSiegeWeaponPayload> CODEC = StreamCodec.unit(INSTANCE);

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
	 * Starts drawing the weapon the sender is riding. Fabric runs this on the server thread.
	 *
	 * @param payload received payload, carries no data
	 * @param context Fabric networking context giving the sending player
	 */
	public static void handle(ReloadSiegeWeaponPayload payload, ServerPlayNetworking.Context context) {
		if (context.player().getVehicle() instanceof SiegeWeaponEntity weapon)
			weapon.tryReload(context.player());
	}
}
