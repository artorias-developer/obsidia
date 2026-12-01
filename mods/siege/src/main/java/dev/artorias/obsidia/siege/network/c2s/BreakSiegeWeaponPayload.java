package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-to-server packet sent when a player starts or stops holding the attack key on a siege weapon.
 *
 * @param entityId network id of the targeted weapon
 * @param breaking {@code true} when breaking starts, {@code false} when it stops
 */
public record BreakSiegeWeaponPayload(int entityId, boolean breaking) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<BreakSiegeWeaponPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("break_siege_weapon"));
    /**
     * Codec of the payload: the weapon id and whether breaking starts.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, BreakSiegeWeaponPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BreakSiegeWeaponPayload::entityId,
            ByteBufCodecs.BOOL, BreakSiegeWeaponPayload::breaking,
            BreakSiegeWeaponPayload::new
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
     * Starts or stops breaking the targeted weapon. The weapon itself validates reach and game mode every tick.
     *
     * @param payload received payload
     * @param context Fabric networking context giving the sending player; runs on the server thread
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
