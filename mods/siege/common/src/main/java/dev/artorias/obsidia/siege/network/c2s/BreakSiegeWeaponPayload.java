package dev.artorias.obsidia.siege.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;

/**
 * Client-to-server packet sent when a player starts or stops holding the attack key on a siege weapon.
 *
 * @param entityId network id of the targeted weapon
 * @param breaking {@code true} when breaking starts, {@code false} when it stops
 */
public record BreakSiegeWeaponPayload(int entityId, boolean breaking) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<BreakSiegeWeaponPayload> TYPE = new PayloadType<>(
            ObsidiaSiege.REGISTRAR.id("break_siege_weapon"), BreakSiegeWeaponPayload::read);

    /**
     * Writes the payload: the entity id of the weapon and whether breaking starts.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
        buf.writeBoolean(this.breaking);
    }

    /**
     * Reads a payload written by {@link #write(FriendlyByteBuf)}.
     *
     * @param buf received data
     * @return the payload
     */
    private static BreakSiegeWeaponPayload read(FriendlyByteBuf buf) {
        return new BreakSiegeWeaponPayload(buf.readVarInt(), buf.readBoolean());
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
     * Starts or stops breaking the targeted weapon. The weapon itself validates reach and game mode every tick.
     *
     * @param payload received payload
     * @param player  player who sent the payload; runs on the server thread
     */
    public static void handle(BreakSiegeWeaponPayload payload, ServerPlayer player) {
        if (!(player.level().getEntity(payload.entityId()) instanceof SiegeWeaponEntity weapon))
            return;

        if (payload.breaking())
            weapon.startBreaking(player);
        else
            weapon.stopBreaking(player);
    }
}
