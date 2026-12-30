package dev.artorias.obsidia.torture.client.registry;

import dev.artorias.obsidia.core.client.api.EntityRendererSink;
import dev.artorias.obsidia.torture.registry.ModEntities;
import net.minecraft.client.renderer.entity.NoopRenderer;

/**
 * Lists the renderers of the mod's entities.
 */
public final class ModEntityRenderers {
    /**
     * Prevents instantiation; the class only holds the registration of the renderers.
     */
    private ModEntityRenderers() {
    }

    /**
     * Passes every entity renderer of the mod to the loader's registration. The seats of a cage, a pillory, a guillotine, a gallows, a burning stake and
     * an iron maiden are never drawn. Called once by the loader part of the mod.
     *
     * @param sink the loader's registration of entity renderers
     */
    public static void register(EntityRendererSink sink) {
        sink.register(ModEntities.CAGE_SEAT, NoopRenderer::new);
        sink.register(ModEntities.PILLORY_SEAT, NoopRenderer::new);
        sink.register(ModEntities.GUILLOTINE_SEAT, NoopRenderer::new);
        sink.register(ModEntities.GALLOWS_SEAT, NoopRenderer::new);
        sink.register(ModEntities.BURNING_STAKE_SEAT, NoopRenderer::new);
        sink.register(ModEntities.IRON_MAIDEN_SEAT, NoopRenderer::new);
    }
}
