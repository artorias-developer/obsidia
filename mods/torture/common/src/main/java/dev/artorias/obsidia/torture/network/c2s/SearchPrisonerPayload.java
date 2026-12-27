package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/**
 * Press of the search key on a prisoner.
 *
 * @param entityId entity id of the prisoner
 */
public record SearchPrisonerPayload(int entityId) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<SearchPrisonerPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("search_prisoner"));
    /**
     * Codec of the payload: the entity id.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, SearchPrisonerPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SearchPrisonerPayload::entityId,
            SearchPrisonerPayload::new
    );

    private static final double REACH_MARGIN = 1.0;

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
     * Opens the search of the prisoner for the sender if it is in reach and {@link Shackles#canSearch} allows it. Runs on
     * the server thread; a packet repeated while any menu is open does nothing.
     *
     * @param payload received payload with the prisoner
     * @param player  player who sent the payload
     */
    public static void handle(SearchPrisonerPayload payload, ServerPlayer player) {
        if (player.level().getEntity(payload.entityId()) instanceof LivingEntity target && player.isAlive()
                && player.containerMenu == player.inventoryMenu && player.canInteractWithEntity(target, REACH_MARGIN)
                && Shackles.canSearch(player, target))
            Shackles.search(player, target);
    }
}
