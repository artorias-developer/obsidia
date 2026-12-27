package dev.artorias.obsidia.torture.network.c2s;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Lock;
import dev.artorias.obsidia.torture.item.KeyItem;
import dev.artorias.obsidia.torture.registry.ModDataComponents;
import java.util.UUID;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/**
 * Client-to-server packet sent when a player confirms the name of a lock on the screen opened by an empty key held
 * with unbound shackles. Unlike other payloads it carries text: the name exists only on the client until then.
 *
 * @param name typed name of the lock; validated by the server
 */
public record BindShacklesPayload(String name) implements CustomPacketPayload {
    /**
     * Payload type, registered in {@code ModPayloads}.
     */
    public static final Type<BindShacklesPayload> TYPE = new Type<>(ObsidiaTorture.REGISTRAR.id("bind_shackles"));
    /**
     * Codec of the payload: the typed name, at most {@link Lock#MAX_NAME_LENGTH} characters (a longer one is refused
     * while decoding).
     */
    public static final StreamCodec<RegistryFriendlyByteBuf, BindShacklesPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(Lock.MAX_NAME_LENGTH), BindShacklesPayload::name,
            BindShacklesPayload::new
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
     * Binds the empty key and the unbound shackles in the sender's hands, whichever holds which, to one new lock with
     * the name. Nothing happens if the name is empty or too long or the hands no longer hold those items, so repeated
     * packets bind nothing more. Runs on the server thread; vanilla sends the changed items back to the client.
     *
     * @param payload received payload with the name
     * @param player  player who sent the payload
     */
    public static void handle(BindShacklesPayload payload, ServerPlayer player) {
        String name = Lock.toName(payload.name());

        if (name == null || player.isSpectator() || !KeyItem.canBind(player))
            return;

        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        if (!((KeyItem.isKey(main) ? main : off).getItem() instanceof KeyItem key))
            return;

        Lock lock = new Lock(UUID.randomUUID(), name, key.getDifficulty());

        main.set(ModDataComponents.LOCK, lock);
        off.set(ModDataComponents.LOCK, lock);
    }
}
