package dev.artorias.obsidia.core.mixin;

import dev.artorias.obsidia.core.model.ShapedEntityLevel;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Common mixin into every level, server and client: counts the shaped entities loaded in it, see
 * {@link ShapedEntityLevel}.
 */
@Mixin(Level.class)
public abstract class LevelMixin implements ShapedEntityLevel {
    @Unique
    private int obsidia$shapedEntities;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LevelMixin() {
    }

    /**
     * Returns how many shaped entities are loaded in this level.
     *
     * @return number of loaded shaped entities
     */
    @Override
    public int obsidia$getShapedEntityCount() {
        return this.obsidia$shapedEntities;
    }

    /**
     * Changes the number of shaped entities loaded in this level.
     *
     * @param delta 1 when one is loaded, -1 when one is unloaded
     */
    @Override
    public void obsidia$addShapedEntities(int delta) {
        this.obsidia$shapedEntities += delta;
    }
}
