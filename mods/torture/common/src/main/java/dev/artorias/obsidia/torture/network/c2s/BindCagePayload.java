package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.api.PlayerReach;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.registry.ModItems;
import net.minecraft.network.FriendlyByteBuf;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Name of a new lock typed for a cage, sent by a client after the player used an empty key on an unbound cage.
 *
 * @param pos  position of the clicked half of the cage
 * @param name the typed name
 */
public record BindCagePayload(BlockPos pos, String name) implements ObsidiaPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final PayloadType<BindCagePayload> TYPE = new PayloadType<>(ObsidiaTorture.REGISTRAR.id("bind_cage"),
            buf -> new BindCagePayload(buf.readBlockPos(), buf.readUtf()));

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
        buf.writeBlockPos(this.pos);
        buf.writeUtf(this.name);
    }

    /**
     * Binds the empty key in the sender's main hand and the cage to one new lock with the name. Nothing happens if the
     * name is empty or too long, the cage is out of reach, gone or already bound, or the main hand no longer holds an
     * empty key, so repeated packets bind nothing more. Runs on the server thread; vanilla sends the changed key back
     * to the client, and the cage sends its new lock to everyone who sees it.
     *
     * @param payload received payload with the position and the name
     * @param player  player who sent the payload
     */
    public static void handle(BindCagePayload payload, ServerPlayer player) {
        String name = Lock.toName(payload.name());
        ItemStack key = player.getMainHandItem();

        if (name == null || player.isSpectator() || !key.is(ModItems.KEY) || Lock.of(key) != null
                || !PlayerReach.canReachBlock(player, payload.pos(), REACH_MARGIN))
            return;

        CageBlockEntity cage = Cages.getCage(player.level(), payload.pos());

        if (cage == null || cage.getLock() != null)
            return;

        Lock lock = new Lock(UUID.randomUUID(), name);

        cage.setLock(lock);
        lock.attach(key);
    }
}
