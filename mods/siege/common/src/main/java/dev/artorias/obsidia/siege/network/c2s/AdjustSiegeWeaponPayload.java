package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.AdjustableWeapon;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner of an {@link AdjustableWeapon} starts or stops holding the increase or
 * the decrease key; sent only when the held direction changes.
 *
 * @param direction 1 while increasing, -1 while decreasing, 0 when neither is held; the server takes only its sign
 */
public record AdjustSiegeWeaponPayload(byte direction) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<AdjustSiegeWeaponPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("adjust_siege_weapon"));
    /**
     * Codec of the payload: the held direction.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, AdjustSiegeWeaponPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BYTE, AdjustSiegeWeaponPayload::direction,
            AdjustSiegeWeaponPayload::new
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
     * Passes the held direction to the adjustable weapon the sender is riding, which checks that the sender is its
     * gunner. Runs on the server thread.
     *
     * @param payload received payload with the held direction
     * @param player  player who sent the payload
     */
    public static void handle(AdjustSiegeWeaponPayload payload, ServerPlayer player) {
        if (player.getVehicle() instanceof AdjustableWeapon weapon)
            weapon.adjust(player, payload.direction());
    }
}
