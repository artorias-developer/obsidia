package dev.artorias.obsidia.core.forge.client.mixin;

import java.util.Map;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.world.entity.EntityType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Client accessor of the renderers of all entities, which vanilla keeps private.
 */
@Mixin(EntityRenderDispatcher.class)
public interface EntityRenderDispatcherAccessor {
    /**
     * Returns the renderers of all entities but players.
     *
     * @return the renderers by entity type
     */
    @Accessor("renderers")
    Map<EntityType<?>, EntityRenderer<?>> obsidia$getRenderers();
}
