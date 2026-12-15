package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.util.function.BiConsumer;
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
     * Registers a client-to-server play payload: the handler the server runs when it arrives. The payload is read on
     * the network thread; the handler runs on the server thread and must validate everything the payload carries.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    public static <T extends ObsidiaPayload> void registerServerbound(PayloadType<T> type,
                                                                      BiConsumer<T, ServerPlayer> handler) {
        ObsidiaPlatform.INSTANCE.registerServerbound(type, handler);
    }

    /**
     * Sends a server-to-client play payload to one player. The channel needs no registration on the server; the client
     * handles it through {@code ObsidiaClientPlatform.registerClientReceiver}.
     *
     * @param player  the player
     * @param payload the payload
     */
    public static void sendToPlayer(ServerPlayer player, ObsidiaPayload payload) {
        ObsidiaPlatform.INSTANCE.sendToPlayer(player, payload);
    }
}
