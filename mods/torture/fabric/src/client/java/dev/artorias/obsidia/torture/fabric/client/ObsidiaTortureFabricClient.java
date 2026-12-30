package dev.artorias.obsidia.torture.fabric.client;

import dev.artorias.obsidia.torture.client.ObsidiaTortureClient;
import dev.artorias.obsidia.torture.client.SearchKey;
import dev.artorias.obsidia.torture.client.registry.ModBlockEntityRenderers;
import dev.artorias.obsidia.torture.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.torture.client.render.entity.BurningStakeRopeLayer;
import dev.artorias.obsidia.torture.client.render.entity.PrisonStrapLayer;
import dev.artorias.obsidia.torture.client.render.entity.SackLayer;
import dev.artorias.obsidia.torture.client.render.entity.ShacklesLayer;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

/**
 * Fabric client initializer of Obsidia Torture: runs the common client initialization, registers the block entity
 * and entity renderers and adds the layers of worn shackles and sacks.
 */
public class ObsidiaTortureFabricClient implements ClientModInitializer {
    /**
     * Creates the initializer. Fabric instantiates it through the {@code client} entrypoint in {@code fabric.mod.json}.
     */
    public ObsidiaTortureFabricClient() {
    }

    /**
     * Initializes the client side of the mod: the common client initialization runs, then the block entity renderers
     * go to vanilla's registration, which Fabric API opens to mods, the entity renderers to Fabric API, and the layer
     * of worn shackles, the one of the rope of a burning stake, the one of the straps of an iron maiden and a guillotine and the one of worn sacks to every living entity renderer, players included. The end of the chain of a hanging cage is drawn
     * with holes, like the chain. The search key is read at the end of every client tick ({@link SearchKey#tick}).
     */
    @Override
    public void onInitializeClient() {
        ObsidiaTortureClient.init();
        ClientTickEvents.END_CLIENT_TICK.register(SearchKey::tick);
        ModBlockEntityRenderers.register(BlockEntityRenderers::register);
        ModEntityRenderers.register(EntityRendererRegistry::register);
        BlockRenderLayerMap.INSTANCE.putBlock(ModBlocks.CAGE, RenderType.cutoutMipped());
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, renderer, helper, context) -> {
            helper.register(ShacklesLayer.forRenderer(renderer));
            helper.register(BurningStakeRopeLayer.forRenderer(renderer));
            helper.register(PrisonStrapLayer.forRenderer(renderer));
            helper.register(SackLayer.forRenderer(renderer));
        });
    }
}
