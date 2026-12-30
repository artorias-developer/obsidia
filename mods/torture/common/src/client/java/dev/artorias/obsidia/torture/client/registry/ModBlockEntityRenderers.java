package dev.artorias.obsidia.torture.client.registry;

import dev.artorias.obsidia.core.client.api.BlockEntityRendererSink;
import dev.artorias.obsidia.torture.client.render.block.BurningStakeRenderer;
import dev.artorias.obsidia.torture.client.render.block.CageRenderer;
import dev.artorias.obsidia.torture.client.render.block.GallowsRenderer;
import dev.artorias.obsidia.torture.client.render.block.GuillotineRenderer;
import dev.artorias.obsidia.torture.client.render.block.IronMaidenRenderer;
import dev.artorias.obsidia.torture.client.render.block.PilloryRenderer;
import dev.artorias.obsidia.torture.registry.ModBlockEntities;

/**
 * Lists the renderers of the mod's block entities.
 */
public final class ModBlockEntityRenderers {
    /**
     * Prevents instantiation; the class only holds the registration of the renderers.
     */
    private ModBlockEntityRenderers() {
    }

    /**
     * Passes every block entity renderer of the mod to the loader's registration. Called once by the loader part of
     * the mod.
     *
     * @param sink the loader's registration of block entity renderers
     */
    public static void register(BlockEntityRendererSink sink) {
        sink.register(ModBlockEntities.CAGE, context -> new CageRenderer());
        sink.register(ModBlockEntities.PILLORY, context -> new PilloryRenderer());
        sink.register(ModBlockEntities.GUILLOTINE, context -> new GuillotineRenderer());
        sink.register(ModBlockEntities.GALLOWS, context -> new GallowsRenderer());
        sink.register(ModBlockEntities.BURNING_STAKE, context -> new BurningStakeRenderer());
        sink.register(ModBlockEntities.IRON_MAIDEN, context -> new IronMaidenRenderer());
    }
}
