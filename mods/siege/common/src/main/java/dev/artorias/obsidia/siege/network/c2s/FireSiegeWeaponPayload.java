package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when a player presses the fire key as the gunner of a siege weapon or while aiming at one
 * nobody sits at.
 *
 * @param entityId network id of the weapon
 */
public record FireSiegeWeaponPayload(int entityId) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<FireSiegeWeaponPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("fire_siege_weapon"), FireSiegeWeaponPayload::read);

    /**
     * Writes the payload: the weapon id.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static FireSiegeWeaponPayload read(FriendlyByteBuf buf) {
        return new FireSiegeWeaponPayload(buf.readVarInt());
    }

    /**
     * Identifies this payload on the network.
     *
     * @return {@link #TYPE}
     */
    @Override
    public PayloadType<?> type() {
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
