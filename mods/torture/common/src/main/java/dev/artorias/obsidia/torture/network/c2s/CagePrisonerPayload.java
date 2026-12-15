package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.block.entity.CageBlockEntity;
import dev.artorias.obsidia.torture.capture.Cages;
import dev.artorias.obsidia.torture.capture.Leading;
import dev.artorias.obsidia.torture.capture.Shackles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;

/**
 * Answer of a captor asked whether to take the shackles off before putting the led prisoner into a cage.
 *
 * @param pos            position of the clicked half of the cage
 * @param removeShackles whether to take the shackles off
 */
public record CagePrisonerPayload(BlockPos pos, boolean removeShackles) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<CagePrisonerPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("cage_prisoner"));
    /**
     * Codec of the payload: the position and the answer.
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, CagePrisonerPayload> CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, CagePrisonerPayload::pos,
            ByteBufCodecs.BOOL, CagePrisonerPayload::removeShackles,
            CagePrisonerPayload::new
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
     * Puts the prisoner the sender leads into the cage, checking everything again: the sender still leads one, the
     * cage is in reach and can take it. With the shackles to come off the sender must carry a key of their lock,
     * otherwise nothing happens and the sender is told; the shackles come off after the prisoner is inside and go to
     * the sender, still bound. Runs on the server thread; a repeated packet finds no led prisoner and does nothing.
     *
     * @param payload received payload with the position and the answer
     * @param player  player who sent the payload
     */
    public static void handle(CagePrisonerPayload payload, ServerPlayer player) {
        LivingEntity prisoner = Leading.getPrisoner(player);

        if (prisoner == null || player.isSpectator() || !player.canInteractWithBlock(payload.pos(), REACH_MARGIN)
                || Cages.check(player, payload.pos(), prisoner) != InteractionResult.SUCCESS)
            return;

        CageBlockEntity cage = Cages.getCage(player.level(), payload.pos());

        if (cage == null)
            return;

        if (payload.removeShackles()) {
            if (!Shackles.hasCarriedKey(player, prisoner)) {
                Shackles.fail(player, "no_key");
                return;
            }
        }

        Cages.cage(player.serverLevel(), cage.getBlockPos(), cage.getBlockState(), player, prisoner);

        if (payload.removeShackles())
            Shackles.releaseWithCarriedKey(player, prisoner);

        player.swing(InteractionHand.MAIN_HAND, true);
    }
}
