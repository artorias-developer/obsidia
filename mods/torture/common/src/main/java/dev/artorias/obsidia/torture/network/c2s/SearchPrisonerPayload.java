package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Press of the search key on a prisoner.
 *
 * @param entityId entity id of the prisoner
 */
public record SearchPrisonerPayload(int entityId) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<SearchPrisonerPayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("search_prisoner"),
            buf -> new SearchPrisonerPayload(buf.readVarInt()));

    private static final double REACH_MARGIN = 1.0;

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
     * Writes the data of the payload.
     *
     * @param buf buffer to write into
     */
    @Override
    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(this.entityId);
    }

    /**
     * Opens the search of the prisoner for the sender if it is in reach and {@link Shackles#canSearch} allows it. Runs on
     * the server thread; a packet repeated while any menu is open does nothing.
     *
     * @param payload received payload with the prisoner
     * @param player  player who sent the payload
     */
    public static void handle(SearchPrisonerPayload payload, ServerPlayer player) {
        if (player.level().getEntity(payload.entityId()) instanceof LivingEntity target && player.isAlive()
                && player.containerMenu == player.inventoryMenu && PlayerReach.canReachEntity(player, target, REACH_MARGIN)
                && Shackles.canSearch(player, target))
            Shackles.search(player, target);
    }
}
