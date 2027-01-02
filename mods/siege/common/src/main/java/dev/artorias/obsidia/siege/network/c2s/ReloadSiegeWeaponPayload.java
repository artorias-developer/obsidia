package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when the gunner presses the reload key, and when a player starts or stops
 * holding it while aiming at a weapon nobody sits at.
 *
 * @param entityId network id of the weapon
 * @param held     {@code true} when the key is pressed, {@code false} when drawing from outside stops
 */
public record ReloadSiegeWeaponPayload(int entityId, boolean held) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<ReloadSiegeWeaponPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("reload_siege_weapon"), ReloadSiegeWeaponPayload::read);

    /**
     * Writes the payload: the weapon id and whether the key is held.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeBoolean(this.held);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static ReloadSiegeWeaponPayload read(FriendlyByteBuf buf) {
        return new ReloadSiegeWeaponPayload(buf.readVarInt(), buf.readBoolean());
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
