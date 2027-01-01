package dev.artorias.obsidia.siege.neoforge.client;

import dev.artorias.obsidia.core.neoforge.NeoforgeInit;
import dev.artorias.obsidia.core.neoforge.client.LivingEntityLayers;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.client.ObsidiaSiegeClient;
import dev.artorias.obsidia.siege.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.siege.client.render.entity.EntangledLayer;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.LoadedAmmoLayer;
import dev.artorias.obsidia.siege.client.render.particle.SmokeCloudParticle;
import dev.artorias.obsidia.siege.client.config.SiegeConfigScreen;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponBreaking;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.common.NeoForge;

/**
 * NeoForge client entrypoint of the siege mod.
 */
@Mod(value = ObsidiaSiege.MOD_ID, dist = Dist.CLIENT)
public class ObsidiaSiegeNeoforgeClient {
    /**
     * Registers the renderers, the particles and the layer of entangled entities, reads the controls and the breaking of siege weapons
     * every tick, forgets their state when leaving a world, and opens the settings from the mod list.
     *
     * @param bus       event bus of the mod
     * @param container container of the mod
     */
    public ObsidiaSiegeNeoforgeClient(IEventBus bus, ModContainer container) {
        NeoforgeInit.client(bus, ObsidiaSiegeClient::init);
        bus.addListener(EntityRenderersEvent.RegisterRenderers.class, event -> ModEntityRenderers.register(event::registerEntityRenderer));
        bus.addListener(RegisterParticleProvidersEvent.class, event ->
                event.registerSpriteSet(ModParticles.SMOKE_CLOUD, SmokeCloudParticle.Provider::new));
        bus.addListener(EntityRenderersEvent.AddLayers.class, event -> LivingEntityLayers.forEach(event, ObsidiaSiegeNeoforgeClient::addLayers));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Pre.class, event -> SiegeWeaponControls.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> SiegeWeaponBreaking.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            SiegeWeaponBreaking.onDisconnect();
            LoadedAmmoLayer.clearDummies();
        });
        container.registerExtensionPoint(IConfigScreenFactory.class, (mod, parent) -> SiegeConfigScreen.createMenu(parent));
    }

    /**
     * Adds the ropes of a bola to a renderer.
     *
     * @param renderer the renderer
     * @param <T>      entity class of the renderer
     * @param <M>      model class of the renderer
     */
    private static <T extends LivingEntity, M extends EntityModel<T>> void addLayers(LivingEntityRenderer<T, M> renderer) {
        renderer.addLayer(EntangledLayer.forRenderer(renderer));
    }
}
