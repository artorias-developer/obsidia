package dev.artorias.obsidia.core.client.api;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * Receives the block entity renderers a mod registers, so the common code lists them and the loader part passes them
 * to the loader's own registration.
 */
@FunctionalInterface
public interface BlockEntityRendererSink {
    /**
     * Registers the renderer of a block entity type.
     *
     * @param type     the block entity type
     * @param provider creates the renderer
     * @param <E>      block entity class of the renderer
     */
    <E extends BlockEntity> void register(BlockEntityType<? extends E> type, BlockEntityRendererProvider<E> provider);
}
