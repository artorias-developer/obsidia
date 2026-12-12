package dev.artorias.obsidia.core.platform;

import com.mojang.serialization.Codec;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import java.nio.file.Path;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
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
     * @param alwaysShow   {@code true} to spawn the particles whatever the distance to the camera and the particle
     *                     setting
     * @param codec        codec of the options in saved data
     * @param deserializer reader of the options from commands and packets
     * @param <T>          options class
     * @return the particle type
     */
    @SuppressWarnings("deprecation")
    <T extends ParticleOptions> ParticleType<T> particleType(boolean alwaysShow, Codec<T> codec,
                                                             ParticleOptions.Deserializer<T> deserializer);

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
     * Registers a client-to-server play payload: the handler the server runs when it arrives. The payload is read on
     * the network thread; the handler runs on the server thread and must validate everything the payload carries.
     *
     * @param type    type of the payload, with an id in the mod's namespace
     * @param handler server-side handler of the payload, given the payload and the player who sent it
     * @param <T>     payload class
     */
    <T extends ObsidiaPayload> void registerServerbound(PayloadType<T> type, BiConsumer<T, ServerPlayer> handler);
}
