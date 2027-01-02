package dev.artorias.obsidia.core.platform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.core.api.EntityAttachment;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * Services of the mod loader that the common code of Obsidia mods needs on both sides. Each loader part of the core
 * implements it and names the implementation in {@code META-INF/services}.
 */
public interface ObsidiaPlatform {
    /**
     * Implementation of the running loader.
     */
    ObsidiaPlatform INSTANCE = Services.load(ObsidiaPlatform.class);

    /**
     * Returns the directory of the configuration files.
     *
     * @return the config directory of the game instance
     */
    Path getConfigDir();

    /**
     * Tells whether the game runs from a development environment instead of a released mod jar.
     *
     * @return {@code true} in a development environment
     */
    boolean isDevelopmentEnvironment();

    /**
     * Finds a file inside the jar (or the output directories in development) of a loaded mod.
     *
     * @param modId id of the mod
     * @param path  path of the file from the root of the mod
     * @return the file, or empty if the mod is not loaded or has no such file
     */
    Optional<Path> findModFile(String modId, String path);

    /**
     * Creates a builder of a creative tab placed after the vanilla tabs.
     *
     * @return the builder
     */
    CreativeModeTab.Builder creativeTabBuilder();

    /**
     * Creates a particle type whose particles carry options, still to be registered.
     *
     * @param alwaysShow  {@code true} to spawn the particles whatever the distance to the camera and the particle setting
     * @param codec       codec of the options in commands and saved data
     * @param streamCodec codec of the options in packets
     * @param <T>         options class
     * @return the particle type
     */
    <T extends ParticleOptions> ParticleType<T> particleType(boolean alwaysShow, MapCodec<T> codec,
                                                             StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec);

    /**
     * Creates a block entity type, still to be registered; vanilla keeps the factory interface of its builder private.
     *
     * @param factory creates the block entity of a block at a position in a state
     * @param blocks  blocks that have this block entity
     * @param <T>     block entity class
     * @return the block entity type
     */
    <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block... blocks);

    /**
     * Builds an entity type without looking for a data fixer, which vanilla has only for its own entities and otherwise
     * logs an error for; not registered.
     *
     * @param builder builder of the entity type
     * @param <T>     entity class
     * @return the entity type
     */
    <T extends Entity> EntityType<T> entityType(EntityType.Builder<T> builder);

    /**
     * Creates a menu type, whose constructor vanilla keeps private; not registered.
     *
     * @param factory creates the client copy of the menu from its id and the player's inventory
     * @param <T>     menu class
     * @return the menu type
     */
    <T extends AbstractContainerMenu> MenuType<T> menuType(BiFunction<Integer, Inventory, T> factory);

    /**
     * Registers a kind of value attached to entities and saved with them, see {@link EntityAttachment}.
     *
     * @param id    id of the attachment in the mod's namespace, also its key in the saved data
     * @param codec codec writing and reading the value in the saved data
     * @param <T>   type of the attached value, immutable
     * @return the attachment
     */
    <T> EntityAttachment<T> entityAttachment(ResourceLocation id, Codec<T> codec);

    /**
     * Adds the parts of large mobs the loader's own entity search finds besides vanilla's, like those of mobs of other mods on
     * NeoForge, without the parts of ender dragons. They lie in no entity section, so a walk over the sections misses them.
     *
     * @param level  level of the search
     * @param except entity the search ignores, or null
     * @param area   area of the search
     * @param filter condition every found entity has to meet
     * @param found  list the parts are added to
     */
    void addEntityParts(Level level, @Nullable Entity except, AABB area, Predicate<? super Entity> filter, List<Entity> found);

    /**
     * Registers a client-to-server play payload: its codec and the handler the server runs when it arrives. The
     * handler runs on the server thread and must validate everything the payload carries.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param codec   codec reading and writing the payload
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                             StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                             BiConsumer<T, ServerPlayer> handler);

    /**
     * Registers a server-to-client play payload and its codec on both sides; the client registers its handler with
     * {@code ObsidiaClientPlatform.registerClientReceiver}.
     *
     * @param type  type of the payload, with an id in the mod's namespace
     * @param codec codec reading and writing the payload
     * @param <T>   payload class
     */
    <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                             StreamCodec<? super RegistryFriendlyByteBuf, T> codec);

    /**
     * Prepares the connection of a test player, which has no client, so that the mods may send it payloads like any other player.
     * Called before the player joins.
     *
     * @param connection the connection, with its channel open
     */
    void prepareTestConnection(Connection connection);

    /**
     * Sends a server-to-client play payload to one player.
     *
     * @param player  the player
     * @param payload the payload
     */
    void sendToPlayer(ServerPlayer player, CustomPacketPayload payload);

    /**
     * Asks the other mods, such as those that protect claimed land, whether a player may use an entity, for an action that
     * does not go through a click on it. The event of a click with the offhand is posted, which every protection listens to.
     *
     * @param player the player
     * @param entity the entity
     * @return {@code false} if a mod refuses the click
     */
    boolean mayUseEntity(ServerPlayer player, Entity entity);
}
