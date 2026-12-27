package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.PrisonBlock;
import dev.artorias.obsidia.torture.block.entity.PrisonBlockEntity;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Name of a new lock typed for a cage, a pillory or a guillotine, sent by a client after the player used an empty key on an unbound one.
 *
 * @param pos  position of the clicked part of the block
 * @param name the typed name
 */
public record BindPrisonPayload(BlockPos pos, String name) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<BindPrisonPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("bind_prison"));
    /**
     * Codec of the payload: the position and the typed name, at most {@link Lock#MAX_NAME_LENGTH} characters (a longer
     * one is refused while decoding).
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, BindPrisonPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BindPrisonPayload::pos,
            ByteBufCodecs.stringUtf8(Lock.MAX_NAME_LENGTH), BindPrisonPayload::name,
            BindPrisonPayload::new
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
     * Binds the empty key in the sender's main hand and the block to one new lock with the name. Nothing happens if the
     * name is empty or too long, the sender is held by a pillory, a guillotine or a gallows, the block is out of reach, gone, has no lock or is already bound, or the
     * main hand no longer holds an empty key, so repeated packets bind nothing more. Runs on the server thread; vanilla sends the changed key back
     * to the client, and the block sends its new lock to everyone who sees it.
     *
     * @param payload received payload with the position and the name
     * @param player  player who sent the payload
     */
    public static void handle(BindPrisonPayload payload, ServerPlayer player) {
        String name = Lock.toName(payload.name());
        ItemStack key = player.getMainHandItem();

        if (name == null || player.isSpectator() || Prisons.isHeld(player) || !(key.getItem() instanceof KeyItem item) || key.has(ModDataComponents.LOCK)
                || !player.canInteractWithBlock(payload.pos(), REACH_MARGIN))
            return;

        PrisonBlockEntity prison = Prisons.getPrison(player.level(), payload.pos());

        if (prison == null || prison.getLock() != null || !(prison.getBlockState().getBlock() instanceof PrisonBlock block) || !block.isLockable())
            return;

        Lock lock = new Lock(UUID.randomUUID(), name, item.getDifficulty());

        prison.setLock(lock);
        key.set(ModDataComponents.LOCK, lock);
    }
}
