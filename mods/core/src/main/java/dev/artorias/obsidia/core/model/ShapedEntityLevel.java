package dev.artorias.obsidia.core.model;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;

/**
 * Chunks of a level that the hitboxes of {@link ShapedEntity shaped entities} may reach, added to {@code Level} by a
 * mixin, so the collision and ray searches skip the shaped entity lookup entirely away from them.
 */
public interface ShapedEntityLevel {
    /**
     * Returns the marked chunks of the level: for every chunk (key {@link net.minecraft.world.level.ChunkPos#asLong})
     * the number of loaded shaped entities whose reach touches it. Chunks no shaped entity reaches are not in the map.
     *
     * @return the marked chunks, changed only by {@link ShapedEntity} on the level's own thread
     */
    Long2IntOpenHashMap obsidia$getShapedChunks();
}
