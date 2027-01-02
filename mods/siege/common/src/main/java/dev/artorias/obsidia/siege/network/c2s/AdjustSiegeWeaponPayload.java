package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.AdjustableWeapon;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner of an {@link AdjustableWeapon}, or a player aiming at one nobody sits at,
 * starts or stops holding the increase or the decrease key; sent only when the held direction changes.
 *
 * @param entityId  network id of the weapon
 * @param direction 1 while increasing, -1 while decreasing, 0 when neither is held; the server takes only its sign
 */
public record AdjustSiegeWeaponPayload(int entityId, byte direction) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<AdjustSiegeWeaponPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("adjust_siege_weapon"), AdjustSiegeWeaponPayload::read);

    /**
     * Writes the payload: the weapon id and the held direction.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeByte(this.direction);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static AdjustSiegeWeaponPayload read(FriendlyByteBuf buf) {
        return new AdjustSiegeWeaponPayload(buf.readVarInt(), buf.readByte());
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
     * Passes the held direction to the adjustable weapon, which checks that the sender may operate it. Runs on the server thread.
     *
     * @param payload received payload with the held direction
     * @param player  player who sent the payload
     */
    public static void handle(AdjustSiegeWeaponPayload payload, ServerPlayer player) {
        if (player.level().getEntity(payload.entityId()) instanceof AdjustableWeapon weapon)
            weapon.adjust(player, payload.direction());
    }
}
