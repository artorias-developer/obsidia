package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner presses the reload key, and when a player starts or stops
 * holding it while aiming at a weapon nobody sits at.
 *
 * @param entityId network id of the weapon
 * @param held     {@code true} when the key is pressed, {@code false} when drawing from outside stops
 */
public record ReloadSiegeWeaponPayload(int entityId, boolean held) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<ReloadSiegeWeaponPayload> TYPE = new Type<>(ObsidiaSiege.REGISTRAR.id("reload_siege_weapon"));
    /**
     * Codec of the payload: the weapon id and whether the key is held.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, ReloadSiegeWeaponPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ReloadSiegeWeaponPayload::entityId,
            ByteBufCodecs.BOOL, ReloadSiegeWeaponPayload::held,
            ReloadSiegeWeaponPayload::new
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
     * Starts drawing the weapon for its gunner, or starts or stops drawing it from outside. The weapon checks the seat,
     * the reach and the hands of the sender. Runs on the server thread.
     *
     * @param payload received payload
     * @param player  player who sent the payload
     */
    public static void handle(ReloadSiegeWeaponPayload payload, ServerPlayer player) {
        if (!(player.level().getEntity(payload.entityId()) instanceof SiegeWeaponEntity weapon))
            return;

        if (!payload.held())
            weapon.stopOutsideReload(player);
        else if (weapon.getGunner() == player)
            weapon.tryReload(player);
        else
            weapon.startOutsideReload(player);
    }
}
