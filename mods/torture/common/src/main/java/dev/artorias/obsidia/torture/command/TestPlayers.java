package dev.artorias.obsidia.torture.command;

import com.mojang.authlib.GameProfile;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.ChatVisiblity;
import net.minecraft.world.level.GameType;

/**
 * Players without a client for the test commands, in the development environment only: real players of the server, like
 * the mock players of vanilla's game tests, whose packets are thrown away. Clients see them as any other player, with the
 * default skin Steve. They leave the game with {@code /obsidia_torture clear}.
 */
final class TestPlayers {
    private static final String NAME = "Steve";
    private static final long ID = 0x6F62736964696100L;
    private static final int DEFAULT_SKINS = 18;
    private static final int STEVE_SKIN = 15;
    private static final int ALL_SKIN_LAYERS = 0x7F;
    private static final int VIEW_DISTANCE = 2;

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private TestPlayers() {
    }

    /**
     * Lets a new test player join, in survival mode and invulnerable, so nothing attacks it.
     *
     * @param level level it stands in
     * @param pos   its position
     * @return the player
     */
    static ServerPlayer join(ServerLevel level, BlockPos pos) {
        MinecraftServer server = level.getServer();
        int number = 1;

        while (server.getPlayerList().getPlayer(getId(number)) != null) {
            number++;
        }

        ClientInformation information = new ClientInformation("en_us", VIEW_DISTANCE, ChatVisiblity.FULL, true, ALL_SKIN_LAYERS, HumanoidArm.RIGHT, false, false);
        GameProfile profile = new GameProfile(getId(number), NAME + number);
        ServerPlayer player = new ServerPlayer(server, level, profile, information);
        Connection connection = new Connection(PacketFlow.SERVERBOUND);

        new EmbeddedChannel(new PacketSink(), connection);
        ObsidiaPlatform.INSTANCE.prepareTestConnection(connection);
        server.getPlayerList().placeNewPlayer(connection, player, new CommonListenerCookie(profile, 0, information, false));

        Entity vehicle = player.getVehicle();

        if (vehicle != null) {
            player.stopRiding();
            vehicle.discard();
        }

        player.setGameMode(GameType.SURVIVAL);
        player.setInvulnerable(true);
        player.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0.0F, 0.0F);
        level.getChunkSource().move(player);
        return player;
    }

    /**
     * Returns the id of a test player: the same for the same number, so their saved data does not pile up, and one that
     * clients give the skin Steve with wide arms.
     *
     * @param number number of the player, from 1
     * @return the id
     */
    private static UUID getId(int number) {
        UUID id = new UUID(ID, (long) number << Byte.SIZE);

        while (Math.floorMod(id.hashCode(), DEFAULT_SKINS) != STEVE_SKIN) {
            id = new UUID(ID, id.getLeastSignificantBits() + 1L);
        }

        return id;
    }

    /**
     * Tells whether a player is one of these.
     *
     * @param entity the entity
     * @return {@code true} for a test player
     */
    static boolean isTestPlayer(Entity entity) {
        return entity instanceof ServerPlayer player && player.getUUID().getMostSignificantBits() == ID;
    }

    /**
     * Lets every test player of a level leave the game.
     *
     * @param level the level
     * @return how many left
     */
    static int leave(ServerLevel level) {
        List<ServerPlayer> players = new ArrayList<>(level.players());

        players.removeIf(player -> !isTestPlayer(player));

        for (ServerPlayer player : players) {
            player.stopRiding();
            level.getServer().getPlayerList().remove(player);
        }

        return players.size();
    }

    /**
     * End of the connection of a test player: drops every packet instead of keeping it.
     */
    private static final class PacketSink extends ChannelOutboundHandlerAdapter {
        /**
         * Creates the sink of one connection.
         */
        private PacketSink() {
        }

        /**
         * Drops a packet and reports it as sent.
         *
         * @param context unused
         * @param message the packet
         * @param promise told that it was sent
         */
        @Override
        public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
            ReferenceCountUtil.release(message);
            promise.setSuccess();
        }
    }
}
