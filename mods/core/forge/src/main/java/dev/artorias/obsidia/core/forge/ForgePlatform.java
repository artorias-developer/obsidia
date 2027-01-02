package dev.artorias.obsidia.core.forge;

import com.mojang.serialization.Codec;
import dev.artorias.obsidia.core.api.EntityAttachment;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import io.netty.buffer.Unpooled;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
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
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.entity.PartEntity;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.event.EventNetworkChannel;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegistryManager;
import org.jetbrains.annotations.Nullable;

/**
 * Forge implementation of {@link ObsidiaPlatform}. Every payload has a network channel of its own, named by the payload, so it looks the same
 * on the wire as on the other loaders. A client or a server without the channels is let in, as there.
 */
public final class ForgePlatform implements ObsidiaPlatform {
    private static final String NETWORK_VERSION = "1";

    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public ForgePlatform() {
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
     * Registers with the registry of Forge, which is open while the mods are initialized ({@link ForgeInit}); the one of vanilla refuses
     * entries of mods.
     *
     * @param registry the registry
     * @param id       id of the entry
     * @param value    the entry
     * @param <V>      type of the entries of the registry
     * @param <T>      type of the entry
     * @return the entry
     */
    @Override
    public <V, T extends V> T register(Registry<V> registry, ResourceLocation id, T value) {
        ForgeRegistry<V> forgeRegistry = RegistryManager.ACTIVE.getRegistry(registry.key().location());

        if (forgeRegistry == null)
            return Registry.register(registry, id, value);

        forgeRegistry.register(id, value);
        return value;
    }

    /**
     * Creates vanilla's builder; Forge places the tab after the vanilla tabs.
     *
     * @return the builder
     */
    @Override
    public CreativeModeTab.Builder creativeTabBuilder() {
        return CreativeModeTab.builder();
    }

    /**
     * Creates a particle type that returns the given codec.
     *
     * @param alwaysShow   {@code true} to spawn the particles whatever the distance to the camera and the particle
     *                     setting
     * @param codec        codec of the options in saved data
     * @param deserializer reader of the options from commands and packets
     * @param <T>          options class
     * @return the particle type
     */
    @Override
    @SuppressWarnings("deprecation")
    public <T extends ParticleOptions> ParticleType<T> particleType(boolean alwaysShow, Codec<T> codec,
                                                                    ParticleOptions.Deserializer<T> deserializer) {
        return new CodecParticleType<>(alwaysShow, codec, deserializer);
    }

    /**
     * Creates the block entity type with vanilla's builder, whose factory interface Forge opens to mods. The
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
     * Creates the menu type with vanilla's constructor, which Forge opens to mods; the menu is in every feature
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
     * Creates a persistent attachment, see {@link ForgeEntityAttachment}.
     *
     * @param id    id of the attachment in the mod's namespace, also its key in the saved data
     * @param codec codec writing and reading the value in the saved data
     * @param <T>   type of the attached value, immutable
     * @return the attachment
     */
    @Override
    public <T> EntityAttachment<T> entityAttachment(ResourceLocation id, Codec<T> codec) {
        return ForgeEntityAttachment.create(id, codec);
    }

    /**
     * Adds the parts Forge keeps for the whole level, like its own entity search; without large mobs it costs a field read.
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
     * Returns the value of the Forge attribute for the reach to blocks.
     *
     * @param player the player
     * @return the reach in blocks, without what creative mode adds
     */
    @Override
    public double getBlockReach(Player player) {
        return player.getAttributeValue(ForgeMod.BLOCK_REACH.get());
    }

    /**
     * Returns the value of the Forge attribute for the reach to entities.
     *
     * @param player the player
     * @return the reach in blocks, without what creative mode adds
     */
    @Override
    public double getEntityReach(Player player) {
        return player.getAttributeValue(ForgeMod.ENTITY_REACH.get());
    }

    /**
     * Opens the channel of the payload; the payload is read on the network thread
     * and handled on the server thread.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    @Override
    public <T extends ObsidiaPayload> void registerServerbound(PayloadType<T> type, BiConsumer<T, ServerPlayer> handler) {
        openChannel(type).addListener((NetworkEvent.ClientCustomPayloadEvent event) -> receive(type, event, (payload, context) -> handler.accept(payload, context.getSender())));
    }

    /**
     * Sends the payload on its channel.
     *
     * @param player  the player
     * @param payload the payload
     */
    @Override
    public void sendToPlayer(ServerPlayer player, ObsidiaPayload payload) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        payload.write(buf);
        player.connection.send(new ClientboundCustomPayloadPacket(payload.type().id(), buf));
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
        InteractionResult cancelled = ForgeHooks.onInteractEntity(player, entity, InteractionHand.OFF_HAND);

        return cancelled == null || cancelled.consumesAction();
    }

    /**
     * Opens the channel of a payload the client receives.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload on the client thread
     * @param <T>     payload class
     */
    public static <T extends ObsidiaPayload> void registerClientbound(PayloadType<T> type, Consumer<T> handler) {
        openChannel(type).addListener((NetworkEvent.ServerCustomPayloadEvent event) -> receive(type, event, (payload, context) -> handler.accept(payload)));
    }

    /**
     * Opens the channel of a payload. Every version of the other side is accepted, also none.
     *
     * @param type type of the payload
     * @return the channel
     */
    private static EventNetworkChannel openChannel(PayloadType<?> type) {
        return NetworkRegistry.newEventChannel(type.id(), () -> NETWORK_VERSION, version -> true, version -> true);
    }

    /**
     * Reads a payload on the network thread and hands it over on the thread of the game.
     *
     * @param type    type of the payload
     * @param event   the received packet
     * @param handler takes the payload and the context of the packet
     * @param <T>     payload class
     */
    private static <T extends ObsidiaPayload> void receive(PayloadType<T> type, NetworkEvent event, BiConsumer<T, NetworkEvent.Context> handler) {
        NetworkEvent.Context context = event.getSource().get();
        T payload = type.reader().apply(event.getPayload());

        context.enqueueWork(() -> handler.accept(payload, context));
        context.setPacketHandled(true);
    }

    /**
     * Particle type with a fixed codec. It is not an anonymous class: CI compiles against the binary Minecraft jar, where both parameters of
     * the constructor of {@link ParticleType} have the same name, which the compiler refuses in an anonymous class.
     *
     * @param <T> options class
     */
    private static final class CodecParticleType<T extends ParticleOptions> extends ParticleType<T> {
        private final Codec<T> codec;

        /**
         * Creates the particle type.
         *
         * @param alwaysShow   {@code true} to spawn the particles whatever the distance to the camera and the particle setting
         * @param codec        codec of the options in saved data
         * @param deserializer reader of the options from commands and packets
         */
        @SuppressWarnings("deprecation")
        private CodecParticleType(boolean alwaysShow, Codec<T> codec, ParticleOptions.Deserializer<T> deserializer) {
            super(alwaysShow, deserializer);
            this.codec = codec;
        }

        /**
         * Returns the codec given to the constructor.
         *
         * @return the codec of the options
         */
        @Override
        public Codec<T> codec() {
            return codec;
        }
    }
}
