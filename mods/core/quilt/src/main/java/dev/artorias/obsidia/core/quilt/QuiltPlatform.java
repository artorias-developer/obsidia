package dev.artorias.obsidia.core.quilt;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import dev.artorias.obsidia.core.api.EntityAttachment;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.BlockPos;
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
import org.jetbrains.annotations.Nullable;
import org.quiltmc.loader.api.QuiltLoader;

/**
 * Quilt implementation of {@link ObsidiaPlatform}: Quilt Loader for the game instance and the mod files, Fabric API
 * (which runs on Quilt) for the registries and the network.
 */
public final class QuiltPlatform implements ObsidiaPlatform {
    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public QuiltPlatform() {
    }

    /**
     * Returns the config directory of Quilt Loader.
     *
     * @return the config directory of the game instance
     */
    @Override
    public Path getConfigDir() {
        return QuiltLoader.getConfigDir();
    }

    /**
     * Asks Quilt Loader whether the game runs from a development environment.
     *
     * @return {@code true} in a development environment
     */
    @Override
    public boolean isDevelopmentEnvironment() {
        return QuiltLoader.isDevelopmentEnvironment();
    }

    /**
     * Finds the file in the mod container of Quilt Loader.
     *
     * @param modId id of the mod
     * @param path  path of the file from the root of the mod
     * @return the file, or empty if the mod is not loaded or has no such file
     */
    @Override
    public Optional<Path> findModFile(String modId, String path) {
        return QuiltLoader.getModContainer(modId).map(mod -> mod.getPath(path)).filter(Files::exists);
    }

    /**
     * Creates the builder with Fabric API, which places the tab on the pages after the vanilla tabs.
     *
     * @return the builder
     */
    @Override
    public CreativeModeTab.Builder creativeTabBuilder() {
        return FabricItemGroup.builder();
    }

    /**
     * Creates the particle type with Fabric API.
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
        return FabricParticleTypes.complex(alwaysShow, codec, streamCodec);
    }

    /**
     * Creates the block entity type with vanilla's builder, whose factory interface Fabric API opens to mods. The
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
     * Builds the entity type with the builder method Fabric API adds, which skips vanilla's search for a data fixer.
     *
     * @param builder builder of the entity type
     * @param <T>     entity class
     * @return the entity type
     */
    @Override
    public <T extends Entity> EntityType<T> entityType(EntityType.Builder<T> builder) {
        return builder.build();
    }

    /**
     * Creates the menu type with vanilla's constructor, which Fabric API opens to mods; the menu is in every feature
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
     * Registers a persistent attachment type with Fabric API's data attachments, which save it with the entity, carry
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
        return new FabricEntityAttachment<>(AttachmentRegistry.createPersistent(id, codec));
    }

    /**
     * Adds nothing: on Quilt only ender dragons have parts.
     *
     * @param level  level of the search
     * @param except entity the search ignores, or null
     * @param area   area of the search
     * @param filter condition every found entity has to meet
     * @param found  list the parts are added to
     */
    @Override
    public void addEntityParts(Level level, @Nullable Entity except, AABB area, Predicate<? super Entity> filter, List<Entity> found) {
    }

    /**
     * Registers the payload type and a global receiver with Fabric API; the receiver runs on the server thread.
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
        PayloadTypeRegistry.playC2S().register(type, codec);
        ServerPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload, context.player()));
    }

    /**
     * Registers the payload type for the server-to-client direction with Fabric API.
     *
     * @param type  type of the payload, with an id in the mod's namespace
     * @param codec codec reading and writing the payload
     * @param <T>   payload class
     */
    @Override
    public <T extends CustomPacketPayload> void registerClientbound(CustomPacketPayload.Type<T> type,
                                                                    StreamCodec<? super RegistryFriendlyByteBuf, T> codec) {
        PayloadTypeRegistry.playS2C().register(type, codec);
    }

    /**
     * Does nothing: a payload can be sent to any connection here.
     *
     * @param connection the connection, with its channel open
     */
    @Override
    public void prepareTestConnection(Connection connection) {
    }

    /**
     * Sends the payload with Fabric API.
     *
     * @param player  the player
     * @param payload the payload
     */
    @Override
    public void sendToPlayer(ServerPlayer player, CustomPacketPayload payload) {
        ServerPlayNetworking.send(player, payload);
    }

    /**
     * Posts the event Fabric API posts for a click on an entity.
     *
     * @param player the player
     * @param entity the entity
     * @return {@code false} if a mod refuses the click
     */
    @Override
    public boolean mayUseEntity(ServerPlayer player, Entity entity) {
        return UseEntityCallback.EVENT.invoker().interact(player, player.serverLevel(), InteractionHand.OFF_HAND, entity, null) != InteractionResult.FAIL;
    }

    /**
     * Entity attachment backed by a Fabric API attachment type.
     *
     * @param type the attachment type
     * @param <T>  type of the attached value
     */
    private record FabricEntityAttachment<T>(AttachmentType<T> type) implements EntityAttachment<T> {
        /**
         * Reads the attachment of the entity.
         *
         * @param entity the entity
         * @return the attached value, or {@code null} if the entity has none
         */
        @Override
        public @Nullable T get(Entity entity) {
            return entity.getAttached(this.type);
        }

        /**
         * Attaches the value to the entity.
         *
         * @param entity the entity
         * @param value  value to attach
         */
        @Override
        public void set(Entity entity, T value) {
            entity.setAttached(this.type, value);
        }

        /**
         * Removes the attachment of the entity.
         *
         * @param entity the entity
         * @return the removed value, or {@code null} if the entity had none
         */
        @Override
        public @Nullable T remove(Entity entity) {
            return entity.removeAttached(this.type);
        }
    }
}
