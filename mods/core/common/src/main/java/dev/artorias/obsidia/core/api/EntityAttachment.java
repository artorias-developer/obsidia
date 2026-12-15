package dev.artorias.obsidia.core.api;

import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/**
 * Value of one kind that a mod attaches to entities, created with {@link ModRegistrar#entityAttachment}. The loader
 * saves it with the entity (in the chunk, or in the player data for a player), so it survives leaving the game and
 * reloading the world, and carries it over when the entity changes dimension or a player is recreated alive (leaving
 * the End). It is dropped when a player dies and respawns and is not carried over when a mob converts into another
 * one (a villager struck by lightning). It is never sent to clients: it is meant for state only the server needs,
 * read and written on the server thread.
 *
 * @param <T> type of the attached value, immutable
 */
public interface EntityAttachment<T> {
    /**
     * Returns the value attached to an entity.
     *
     * @param entity the entity
     * @return the attached value, or {@code null} if the entity has none
     */
    @Nullable
    T get(Entity entity);

    /**
     * Attaches a value to an entity, replacing the one it had.
     *
     * @param entity the entity
     * @param value  value to attach
     */
    void set(Entity entity, T value);

    /**
     * Removes the value attached to an entity.
     *
     * @param entity the entity
     * @return the removed value, or {@code null} if the entity had none
     */
    @Nullable
    T remove(Entity entity);
}
