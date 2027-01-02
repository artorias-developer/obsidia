package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when a player presses the fire key as the gunner of a siege weapon or while aiming at one
 * nobody sits at.
 *
 * @param entityId network id of the weapon
 */
public record FireSiegeWeaponPayload(int entityId) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<FireSiegeWeaponPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("fire_siege_weapon"));
    /**
     * Codec of the payload: the weapon id.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, FireSiegeWeaponPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, FireSiegeWeaponPayload::entityId,
            FireSiegeWeaponPayload::new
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
     * Fires the weapon, which checks that the sender may operate it. Runs on the server thread.
     *
     * @param payload received payload
     * @param player  player who sent the payload
     */
    public static void handle(FireSiegeWeaponPayload payload, ServerPlayer player) {
        if (player.level().getEntity(payload.entityId()) instanceof SiegeWeaponEntity weapon)
            weapon.tryFire(player);
    }
}
