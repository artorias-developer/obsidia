package dev.artorias.obsidia.core.mixin;

import dev.artorias.obsidia.core.model.ShapedEntityLevel;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * Common mixin into every level, server and client: keeps the chunks the shaped entities loaded in it may reach and
 * hands out its entity sections, see {@link ShapedEntityLevel}.
 */
@Mixin(Level.class)
public abstract class LevelMixin implements ShapedEntityLevel {
    @Unique
    private final Long2IntOpenHashMap obsidia$shapedChunks = new Long2IntOpenHashMap();

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private LevelMixin() {
    }

    /**
     * Returns the chunks of this level the loaded shaped entities may reach.
     *
     * @return the marked chunks with the number of shaped entities reaching each
     */
    @Override
    public Long2IntOpenHashMap obsidia$getShapedChunks() {
        return this.obsidia$shapedChunks;
    }

    /**
     * Returns the entity sections behind the level's entity getter, read through {@link LevelEntityGetterAdapterAccessor}.
     *
     * @return the section storage, or null when the getter is not vanilla's adapter
     */
    @Override
    @Nullable
    @SuppressWarnings("unchecked")
    public EntitySectionStorage<Entity> obsidia$getEntitySections() {
        return getEntities() instanceof LevelEntityGetterAdapter<Entity> adapter
                ? ((LevelEntityGetterAdapterAccessor<Entity>) (Object) adapter).obsidia$getSectionStorage()
                : null;
    }

    /**
     * Shadows the level's entity getter.
     *
     * @return the entity getter of the level
     */
    @Shadow
    protected abstract LevelEntityGetter<Entity> getEntities();
}
