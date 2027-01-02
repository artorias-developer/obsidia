package dev.artorias.obsidia.core.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.core.api.EntityAttachment;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.Connection;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * NeoForge implementation of {@link ObsidiaPlatform}. NeoForge takes payloads only in an event of its own, so they are kept here
 * until {@link #registerPayloads} runs.
 */
public final class NeoforgePlatform implements ObsidiaPlatform {
    private static final String NETWORK_VERSION = "1";
    private static final List<Consumer<PayloadRegistrar>> PAYLOADS = new ArrayList<>();
    private static final Map<CustomPacketPayload.Type<?>, Consumer<CustomPacketPayload>> CLIENT_RECEIVERS = new HashMap<>();

    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public NeoforgePlatform() {
    }

    /**
     * Returns the config directory of FML.
     *
     * @return the config directory of the game instance
     */
    @Override
    public Path getConfigDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    /**
     * Asks FML whether the game runs from a development environment.
     *
     * @return {@code true} in a development environment
     */
    @Override
    public boolean isDevelopmentEnvironment() {
        return !FMLEnvironment.production;
    }

    /**
     * Finds the file in the mod file of FML.
     *
     * @param modId id of the mod
     * @param path  path of the file from the root of the mod
     * @return the file, or empty if the mod is not loaded or has no such file
     */
    @Override
    public Optional<Path> findModFile(String modId, String path) {
        return Optional.ofNullable(ModList.get().getModFileById(modId)).map(mod -> mod.getFile().findResource(path)).filter(Files::exists);
    }

    /**
     * Creates vanilla's builder; NeoForge places the tab after the vanilla tabs.
     *
     * @return the builder
     */
    @Override
    public CreativeModeTab.Builder creativeTabBuilder() {
        return CreativeModeTab.builder();
    }

    /**
     * Creates a particle type that returns the given codecs.
     *
     * @param alwaysShow  {@code true} to spawn the particles whatever the distance to the camera and the particle setting
     * @param codec       codec of the options in commands and saved data
     * @param streamCodec codec of the options in packets
     * @param <T>         options class
     * @return the particle type
     */
    @Override
    public <T extends ParticleOptions> ParticleType<T> particleType(boolean alwaysShow, MapCodec<T> codec,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec) {
        return new ParticleType<>(alwaysShow) {
            @Override
            public MapCodec<T> codec() {
                return codec;
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec;
            }
        };
    }

    /**
     * Creates the block entity type with vanilla's builder, whose factory interface NeoForge opens to mods. The
     * data fixer type is null: vanilla has none for the blocks of mods.
     *
     * @param factory creates the block entity of a block at a position in a state
     * @param blocks  blocks that have this block entity
     * @param <T>     block entity class
     * @return the block entity type
     */
    @Override
    public <T extends BlockEntity> BlockEntityType<T> blockEntityType(BiFunction<BlockPos, BlockState, T> factory, Block... blocks) {
        return BlockEntityType.Builder.of(factory::apply, blocks).build(null);
    }

    /**
     * Builds the entity type. Vanilla looks for a data fixer of the name, which no entity of a mod has; the empty name finds none.
     *
     * @param builder builder of the entity type
     * @param <T>     entity class
     * @return the entity type
     */
    @Override
    public <T extends Entity> EntityType<T> entityType(EntityType.Builder<T> builder) {
        return builder.build("");
    }

    /**
     * Creates the menu type with vanilla's constructor, which NeoForge opens to mods; the menu is in every feature
     * set.
     *
     * @param factory creates the client copy of the menu from its id and the player's inventory
     * @param <T>     menu class
     * @return the menu type
     */
    @Override
    public <T extends AbstractContainerMenu> MenuType<T> menuType(BiFunction<Integer, Inventory, T> factory) {
        return new MenuType<>(factory::apply, FeatureFlags.VANILLA_SET);
    }

    /**
     * Registers a persistent attachment type with the data attachments of NeoForge, which save it with the entity, carry
     * it over a change of dimension and a player recreated alive, and drop it on death and mob conversion because it
     * is not marked to be copied on death.
     *
     * @param id    id of the attachment in the mod's namespace, also its key in the saved data
     * @param codec codec writing and reading the value in the saved data
     * @param <T>   type of the attached value, immutable
     * @return the attachment
     */
    @Override
    public <T> EntityAttachment<T> entityAttachment(ResourceLocation id, Codec<T> codec) {
        AttachmentType<T> type = AttachmentType.<T>builder(() -> {
            throw new IllegalStateException("The attachment " + id + " has no default value");
        }).serialize(codec).build();

        return new NeoforgeEntityAttachment<>(Registry.register(NeoForgeRegistries.ATTACHMENT_TYPES, id, type));
    }

    /**
     * Adds the parts NeoForge keeps for the whole level, like its own entity search; without large mobs it costs a field read.
     *
     * @param level  level of the search
     * @param except entity the search ignores, or null
     * @param area   area of the search
     * @param filter condition every found entity has to meet
     * @param found  list the parts are added to
     */
    @Override
    public void addEntityParts(Level level, @Nullable Entity except, AABB area, Predicate<? super Entity> filter, List<Entity> found) {
        Collection<PartEntity<?>> parts = level.getPartEntities();

        if (parts.isEmpty())
            return;

        for (PartEntity<?> part : parts) {
            if (part != except && !(part instanceof EnderDragonPart) && part.getBoundingBox().intersects(area) && filter.test(part))
                found.add(part);
        }
    }

    /**
     * Keeps the payload type and its handler for the registration event of NeoForge; the handler runs on the server thread.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param codec   codec reading and writing the payload
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    @Override
    public <T extends CustomPacketPayload> void registerServerbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec,
                                                                    BiConsumer<T, ServerPlayer> handler) {
        PAYLOADS.add(registrar -> registrar.playToServer(type, codec, (payload, context) -> handler.accept(payload, (ServerPlayer) context.player())));
    }

    /**
     * Keeps the payload type for the registration event of NeoForge. The client sets what receives it with
     * {@link #setClientReceiver}.
     *
     * @param type  type of the payload, with an id in the mod's namespace
     * @param codec codec reading and writing the payload
     * @param <T>   payload class
     */
    @Override
    public <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        PAYLOADS.add(registrar -> registrar.playToClient(type, codec, (payload, context) -> CLIENT_RECEIVERS.get(type).accept(payload)));
    }

    /**
     * Sets what receives a payload on the client, where it runs on the client thread.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload
     * @param <T>     payload class
     */
    @SuppressWarnings("unchecked")
    public static <T extends CustomPacketPayload> void setClientReceiver(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
        CLIENT_RECEIVERS.put(type, payload -> handler.accept((T) payload));
    }

    /**
     * Registers the payloads of all Obsidia mods. They are optional, so a client with the mods may still join a server without them, as on
     * the other loaders.
     *
     * @param event the registration event
     */
    static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(NETWORK_VERSION).optional();

        PAYLOADS.forEach(payload -> payload.accept(registrar));
    }

    /**
     * Marks every payload as taken by the connection, as NeoForge does for the players of its game tests. Without it NeoForge throws when a
     * mod sends one to the joining player.
     *
     * @param connection the connection, with its channel open
     */
    @Override
    public void prepareTestConnection(Connection connection) {
        NetworkRegistry.configureMockConnection(connection);
    }

    /**
     * Sends the payload with NeoForge. A client that does not take the payload gets nothing, as on the other loaders; NeoForge would
     * throw an exception.
     *
     * @param player  the player
     * @param payload the payload
     */
    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection.hasChannel(payload))
            PacketDistributor.sendToPlayer(player, payload);
    }

    /**
     * Posts the event of a click on an entity; a cancelled one refuses it unless a mod says it handled the click.
     *
     * @param player the player
     * @param entity the entity
     * @return {@code false} if a mod refuses the click
     */
    @Override
    public boolean mayUseEntity(ServerPlayer player, Entity entity) {
        InteractionResult cancelled = CommonHooks.onInteractEntity(player, entity, InteractionHand.OFF_HAND);

        return cancelled == null || cancelled.consumesAction();
    }

    /**
     * Entity attachment backed by a NeoForge attachment type.
     *
     * @param type the attachment type
     * @param <T>  type of the attached value
     */
    private record NeoforgeEntityAttachment<T>(AttachmentType<T> type) implements EntityAttachment<T> {
        /**
         * Reads the attachment of the entity.
         *
         * @param entity the entity
         * @return the attached value, or {@code null} if the entity has none
         */
        @Override
        public @Nullable T get(Entity entity) {
            return entity.getExistingDataOrNull(this.type);
        }

        /**
         * Attaches the value to the entity.
         *
         * @param entity the entity
         * @param value  value to attach
         */
        @Override
        public void set(Entity entity, T value) {
            entity.setData(this.type, value);
        }

        /**
         * Removes the attachment of the entity.
         *
         * @param entity the entity
         * @return the removed value, or {@code null} if the entity had none
         */
        @Override
        public @Nullable T remove(Entity entity) {
            return entity.removeData(this.type);
        }
    }
}
