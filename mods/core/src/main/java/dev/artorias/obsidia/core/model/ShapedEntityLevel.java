package dev.artorias.obsidia.core.model;

/**
 * Counter of the {@link ShapedEntity shaped entities} loaded in a level, added to {@code Level} by a mixin, so the
 * collision and ray searches skip the shaped entity lookup entirely in a level that has none.
 */
public interface ShapedEntityLevel {
    /**
     * Returns how many shaped entities are loaded in the level.
     *
     * @return number of loaded shaped entities
     */
    int obsidia$getShapedEntityCount();

    /**
     * Changes the number of loaded shaped entities.
     *
     * @param delta 1 when one is loaded, -1 when one is unloaded
     */
    void obsidia$addShapedEntities(int delta);
}
