package dev.artorias.obsidia.torture.forge.client;

import dev.artorias.obsidia.core.forge.ForgeInit;
import dev.artorias.obsidia.core.forge.client.LivingEntityLayers;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.client.EscapeBar;
import dev.artorias.obsidia.torture.client.ObsidiaTortureClient;
import dev.artorias.obsidia.torture.client.SearchKey;
import dev.artorias.obsidia.torture.client.config.TortureConfigScreen;
import dev.artorias.obsidia.torture.client.registry.ModBlockEntityRenderers;
import dev.artorias.obsidia.torture.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.torture.client.render.entity.BurningStakeRopeLayer;
import dev.artorias.obsidia.torture.client.render.entity.PrisonStrapLayer;
import dev.artorias.obsidia.torture.client.render.entity.SackLayer;
import dev.artorias.obsidia.torture.client.render.entity.ShacklesLayer;
import dev.artorias.obsidia.torture.registry.ModBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge client part of the torture mod.
 */
@Mod.EventBusSubscriber(modid = ObsidiaTorture.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ObsidiaTortureForgeClient {
    /**
     * Prevents instantiation; Forge calls the static listener.
     */
    private ObsidiaTortureForgeClient() {
    }

    /**
     * Registers the renderers and the layers of worn and held prisoners, draws the bars of the cage with holes, reads the
     * search key every tick, and opens the settings from the mod list. The bar of an escape is an overlay where the jump bar of a
     * mount is, and the experience bar makes room for it, as Forge draws the HUD in overlays and no longer calls the vanilla method the common
     * mixin hooks.
     *
     * @param construction the construction of the mod, which comes before every other event
     */
    @SubscribeEvent
    @SuppressWarnings("deprecation")
    public static void construct(FMLConstructModEvent construction) {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.client(bus, ObsidiaTortureClient::init);
        bus.addListener(ObsidiaTortureForgeClient::registerRenderers);
        ForgeInit.listen(bus, EntityRenderersEvent.AddLayers.class, event -> LivingEntityLayers.forEach(event, ObsidiaTortureForgeClient::addLayers));
        ForgeInit.listen(bus, FMLClientSetupEvent.class, event -> ItemBlockRenderTypes.setRenderLayer(ModBlocks.CAGE, RenderType.cutoutMipped()));
        ForgeInit.listen(bus, RegisterGuiOverlaysEvent.class, event ->
                event.registerAbove(VanillaGuiOverlay.JUMP_BAR.id(), "escape_bar", (gui, graphics, partialTick, width, height) -> {
                    if (!Minecraft.getInstance().options.hideGui)
                        EscapeBar.render(graphics, partialTick);
                }));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, RenderGuiOverlayEvent.Pre.class, event -> {
            if (event.getOverlay() == VanillaGuiOverlay.EXPERIENCE_BAR.type() && EscapeBar.getSeat() != null)
                event.setCanceled(true);
        });
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.ClientTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END)
                SearchKey.tick(Minecraft.getInstance());
        });
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () ->
                new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> TortureConfigScreen.createMenu(parent)));
    }

    /**
     * Registers the renderers of the entities and of the prisons.
     *
     * @param event the event in which renderers are registered
     */
    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ModEntityRenderers.register(event::registerEntityRenderer);
        ModBlockEntityRenderers.register(event::registerBlockEntityRenderer);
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
