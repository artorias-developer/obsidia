package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Registration of the payloads of Obsidia mods.
 */
public final class ObsidiaNetworking {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private ObsidiaNetworking() {
    }

    /**
     * Registers a client-to-server play payload: its codec and the handler the server runs when it arrives. The
     * handler runs on the server thread and must validate everything the payload carries.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param codec   codec reading and writing the payload
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    public static <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                                           StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                           BiConsumer<T, ServerPlayer> handler) {
        ObsidiaPlatform.INSTANCE.registerServerbound(type, codec, handler);
    }
}
