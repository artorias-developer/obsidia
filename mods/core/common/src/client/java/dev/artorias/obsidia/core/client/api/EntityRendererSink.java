package dev.artorias.obsidia.core.client.api;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * Receives the entity renderers a mod registers, so the common code lists them and the loader part passes them to the
 * loader's own registration.
 */
@FunctionalInterface
public interface EntityRendererSink {
    /**
     * Registers the renderer of an entity type.
     *
     * @param type     the entity type
     * @param provider creates the renderer
     * @param <E>      entity class of the renderer
     */
    <E extends Entity> void register(EntityType<? extends E> type, EntityRendererProvider<E> provider);
}
