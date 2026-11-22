package dev.artorias.obsidia.core.mixin;

import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.EntitySectionStorage;
import net.minecraft.world.level.entity.LevelEntityGetterAdapter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Common accessor of the section storage behind a level's entity getter, so the ray search of shaped entities can
 * walk the entity sections itself, see {@link dev.artorias.obsidia.core.model.ShapedEntities#findRayCandidates}.
 *
 * @param <T> type of the stored entities
 */
@Mixin(LevelEntityGetterAdapter.class)
public interface LevelEntityGetterAdapterAccessor<T extends EntityAccess> {
    /**
     * Returns the section storage the getter searches.
     *
     * @return the entity sections
     */
    @Accessor("sectionStorage")
    EntitySectionStorage<T> obsidia$getSectionStorage();
}
