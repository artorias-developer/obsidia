package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner presses the fire key while mounted on a siege weapon. Carries no data.
 */
public record FireSiegeWeaponPayload() implements CustomPacketPayload {
    /**
     * The only instance; the payload carries no data.
     */
    public static final FireSiegeWeaponPayload INSTANCE = new FireSiegeWeaponPayload();
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<FireSiegeWeaponPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("fire_siege_weapon"));
    /**
     * Codec of the payload; it writes nothing.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, FireSiegeWeaponPayload> CODEC = StreamCodec.unit(INSTANCE);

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
     * Fires the weapon the sender is riding. Runs on the server thread.
     *
     * @param payload received payload, carries no data
     * @param player  player who sent the payload
     */
    public static void handle(FireSiegeWeaponPayload payload, ServerPlayer player) {
        if (player.getVehicle() instanceof SiegeWeaponEntity weapon)
            weapon.tryFire(player);
    }
}
