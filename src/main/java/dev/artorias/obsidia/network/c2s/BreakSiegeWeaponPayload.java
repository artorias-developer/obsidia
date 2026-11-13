package dev.artorias.obsidia.network.c2s;

import dev.artorias.obsidia.Obsidia;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

public record BreakSiegeWeaponPayload(int entityId, boolean breaking) implements CustomPacketPayload {
	public static final Type<BreakSiegeWeaponPayload> TYPE = new Type<>(Obsidia.id("break_siege_weapon"));
	public static final StreamCodec<RegistryFriendlyByteBuf, BreakSiegeWeaponPayload> CODEC = StreamCodec.composite(
			ByteBufCodecs.VAR_INT, BreakSiegeWeaponPayload::entityId,
			ByteBufCodecs.BOOL, BreakSiegeWeaponPayload::breaking,
			BreakSiegeWeaponPayload::new
	);

	/**
	 * Sent by the client when a player starts or stops holding the attack key on a siege weapon.
	 */
	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/**
	 * Starts or stops breaking the targeted weapon. The weapon itself validates reach and game mode every tick.
	 */
	public static void handle(BreakSiegeWeaponPayload payload, ServerPlayNetworking.Context context) {
		if (!(context.player().level().getEntity(payload.entityId()) instanceof SiegeWeaponEntity weapon))
			return;

		if (payload.breaking())
			weapon.startBreaking(context.player());
		else
			weapon.stopBreaking(context.player());
	}
}
