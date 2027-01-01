package dev.artorias.obsidia.torture.neoforge.client;

import dev.artorias.obsidia.core.client.api.BlockEntityRendererSink;
import dev.artorias.obsidia.core.neoforge.NeoforgeInit;
import dev.artorias.obsidia.core.neoforge.client.LivingEntityLayers;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.client.EscapeBar;
import dev.artorias.obsidia.torture.client.ObsidiaTortureClient;
import dev.artorias.obsidia.torture.client.SearchKey;
import dev.artorias.obsidia.torture.client.registry.ModBlockEntityRenderers;
import dev.artorias.obsidia.torture.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.torture.client.render.entity.BurningStakeRopeLayer;
import dev.artorias.obsidia.torture.client.render.entity.PrisonStrapLayer;
import dev.artorias.obsidia.torture.client.render.entity.SackLayer;
import dev.artorias.obsidia.torture.client.render.entity.ShacklesLayer;
import dev.artorias.obsidia.torture.client.config.TortureConfigScreen;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge client entrypoint of the torture mod.
 */
@Mod(value = ObsidiaTorture.MOD_ID, dist = Dist.CLIENT)
public class ObsidiaTortureNeoforgeClient {
    /**
     * Registers the renderers and the layers of worn and held prisoners, draws the bars of the cage with holes, reads the
     * search key every tick, and opens the settings from the mod list. The bar of an escape is a layer where the jump bar of a mount
     * is, as NeoForge draws the HUD in layers and no longer calls the vanilla method the common mixin hooks.
     *
     * @param bus       event bus of the mod
     * @param container container of the mod
     */
    @SuppressWarnings("deprecation")
    public ObsidiaTortureNeoforgeClient(IEventBus bus, ModContainer container) {
        NeoforgeInit.client(bus, ObsidiaTortureClient::init);
        bus.addListener(ObsidiaTortureNeoforgeClient::registerRenderers);
        bus.addListener(EntityRenderersEvent.AddLayers.class, event -> LivingEntityLayers.forEach(event, ObsidiaTortureNeoforgeClient::addLayers));
        bus.addListener(FMLClientSetupEvent.class, event -> ItemBlockRenderTypes.setRenderLayer(ModBlocks.CAGE, RenderType.cutoutMipped()));
        bus.addListener(RegisterGuiLayersEvent.class, event -> event.registerAbove(VanillaGuiLayers.JUMP_METER,
                ObsidiaTorture.REGISTRAR.id("escape_bar"), (graphics, deltaTracker) -> {
                    if (!Minecraft.getInstance().options.hideGui)
                        EscapeBar.render(graphics, deltaTracker.getGameTimeDeltaPartialTick(false));
                }));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> SearchKey.tick(Minecraft.getInstance()));
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> TortureConfigScreen.createMenu(parent));
    }

    /**
     * Registers the renderers of the entities and of the prisons.
     *
     * @param event the event in which renderers are registered
     */
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ModEntityRenderers.register(event::registerEntityRenderer);
        ModBlockEntityRenderers.register(new BlockEntityRendererSink() {
            @Override
            public <E extends BlockEntity> void register(BlockEntityType<? extends E> type, BlockEntityRendererProvider<E> provider) {
                event.registerBlockEntityRenderer(type, context -> new PrisonRenderer<>(provider.create(context)));
            }
        });
    }

    /**
     * Adds the shackles, the rope of the stake, the straps and the sack to a renderer.
     *
     * @param renderer the renderer
     * @param <T>      entity class of the renderer
     * @param <M>      model class of the renderer
     */
    private static <T extends LivingEntity, M extends EntityModel<T>> void addLayers(LivingEntityRenderer<T, M> renderer) {
        renderer.addLayer(ShacklesLayer.forRenderer(renderer));
        renderer.addLayer(BurningStakeRopeLayer.forRenderer(renderer));
        renderer.addLayer(PrisonStrapLayer.forRenderer(renderer));
        renderer.addLayer(SackLayer.forRenderer(renderer));
    }
}
