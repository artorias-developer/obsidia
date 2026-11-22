package dev.artorias.obsidia.core.model;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.EntitySectionStorage;
import org.jetbrains.annotations.Nullable;

/**
 * Chunks of a level that the hitboxes of {@link ShapedEntity shaped entities} may reach, added to {@code Level} by a
 * mixin, so the collision and ray searches skip the shaped entity lookup entirely away from them; also gives the ray
 * search the level's entity sections, so it finds vanilla and shaped candidates in one pass.
 */
public interface ShapedEntityLevel {
    /**
     * Returns the marked chunks of the level: for every chunk (key {@link net.minecraft.world.level.ChunkPos#asLong})
     * the number of loaded shaped entities whose reach touches it. Chunks no shaped entity reaches are not in the map.
     *
     * @return the marked chunks, changed only by {@link ShapedEntity} on the level's own thread
     */
    Long2IntOpenHashMap obsidia$getShapedChunks();

    /**
     * Returns the entity sections of the level, which vanilla's entity searches walk.
     *
     * @return the section storage of the level's entity getter, or null when another mod replaced the getter
     */
    @Nullable
    EntitySectionStorage<Entity> obsidia$getEntitySections();
}
