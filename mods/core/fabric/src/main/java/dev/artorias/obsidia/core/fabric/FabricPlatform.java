package dev.artorias.obsidia.core.fabric;

import com.mojang.serialization.Codec;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Fabric implementation of {@link ObsidiaPlatform}, made of Fabric Loader and Fabric API facilities.
 */
public final class FabricPlatform implements ObsidiaPlatform {
    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public FabricPlatform() {
    }

    /**
     * Returns the config directory of Fabric Loader.
     *
     * @return the config directory of the game instance
     */
    @Override
    public Path getConfigDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    /**
     * Asks Fabric Loader whether the game runs from a development environment.
     *
     * @return {@code true} in a development environment
     */
    @Override
    public boolean isDevelopmentEnvironment() {
        return FabricLoader.getInstance().isDevelopmentEnvironment();
    }

    /**
     * Finds the file in the mod container of Fabric Loader.
     *
     * @param modId id of the mod
     * @param path  path of the file from the root of the mod
     * @return the file, or empty if the mod is not loaded or has no such file
     */
    @Override
    public Optional<Path> findModFile(String modId, String path) {
        return FabricLoader.getInstance().getModContainer(modId).flatMap(mod -> mod.findPath(path));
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
     * Creates the particle type as a vanilla subclass; the one of Fabric API has no codec.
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
        return new ParticleType<>(alwaysShow, deserializer) {
            @Override
            public Codec<T> codec() {
                return codec;
            }
        };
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
     * Registers a global receiver of the payload channel with Fabric API; the payload is read on the network thread
     * and handled on the server thread.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    @Override
    public <T extends ObsidiaPayload> void registerServerbound(PayloadType<T> type, BiConsumer<T, ServerPlayer> handler) {
        ServerPlayNetworking.registerGlobalReceiver(type.id(), (server, player, listener, buf, sender) -> {
            T payload = type.reader().apply(buf);

            server.execute(() -> handler.accept(payload, player));
        });
    }
}
