package dev.artorias.obsidia.siege.forge.client;

import dev.artorias.obsidia.core.forge.ForgeInit;
import dev.artorias.obsidia.core.forge.client.LivingEntityLayers;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import dev.artorias.obsidia.siege.client.ObsidiaSiegeClient;
import dev.artorias.obsidia.siege.client.config.SiegeConfigScreen;
import dev.artorias.obsidia.siege.client.hud.SiegeWeaponHud;
import dev.artorias.obsidia.siege.client.registry.ModEntityRenderers;
import dev.artorias.obsidia.siege.client.render.entity.EntangledLayer;
import dev.artorias.obsidia.siege.client.render.entity.siege.base.LoadedAmmoLayer;
import dev.artorias.obsidia.siege.client.render.particle.SmokeCloudParticle;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponBreaking;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import dev.artorias.obsidia.siege.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge client part of the siege mod.
 */
@Mod.EventBusSubscriber(modid = ObsidiaSiege.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ObsidiaSiegeForgeClient {
    private static final int FOOD_BAR_HEIGHT = 10;

    /**
     * Prevents instantiation; Forge calls the static listener.
     */
    private ObsidiaSiegeForgeClient() {
    }

    /**
     * Registers the renderers, the particles and the layer of entangled entities, reads the controls and the breaking of siege weapons
     * every tick, forgets their state when leaving a world, and opens the settings from the mod list. The health
     * of the weapon takes the place of the food bar, as Forge draws the HUD in overlays and no longer calls the vanilla methods the common
     * mixin hooks.
     *
     * @param construction the construction of the mod, which comes before every other event
     */
    @SubscribeEvent
    public static void construct(FMLConstructModEvent construction) {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        ForgeInit.client(bus, ObsidiaSiegeClient::init);
        ForgeInit.listen(bus, EntityRenderersEvent.RegisterRenderers.class, event -> ModEntityRenderers.register(event::registerEntityRenderer));
        ForgeInit.listen(bus, RegisterParticleProvidersEvent.class, event ->
                event.registerSpriteSet(ModParticles.SMOKE_CLOUD, SmokeCloudParticle.Provider::new));
        ForgeInit.listen(bus, EntityRenderersEvent.AddLayers.class, event -> LivingEntityLayers.forEach(event, ObsidiaSiegeForgeClient::addLayers));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.ClientTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.START)
                SiegeWeaponControls.tick(Minecraft.getInstance());
        });
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.ClientTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END)
                SiegeWeaponBreaking.tick(Minecraft.getInstance());
        });
        ForgeInit.listen(MinecraftForge.EVENT_BUS, ClientPlayerNetworkEvent.LoggingOut.class, event -> {
            SiegeWeaponBreaking.onDisconnect();
            LoadedAmmoLayer.clearDummies();
        });
        ForgeInit.listen(bus, RegisterGuiOverlaysEvent.class, event -> event.registerAbove(VanillaGuiOverlay.MOUNT_HEALTH.id(), "siege_weapon_health",
                (gui, graphics, partialTick, width, height) -> renderHealth(graphics)));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, RenderGuiOverlayEvent.Pre.class, ObsidiaSiegeForgeClient::hideFood);
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class, () ->
                new ConfigScreenHandler.ConfigScreenFactory((minecraft, parent) -> SiegeConfigScreen.createMenu(parent)));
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

    /**
     * Draws the health of the siege weapon the player operates.
     *
     * @param graphics GUI graphics to draw with
     */
    private static void renderHealth(GuiGraphics graphics) {
        SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

        if (weapon != null && !Minecraft.getInstance().options.hideGui)
            SiegeWeaponHud.renderHealth(graphics, weapon);
    }

    /**
     * Leaves out the food bar while operating a siege weapon and keeps its height free, so the air bubbles stay above it.
     *
     * @param event the overlay about to be drawn
     */
    private static void hideFood(RenderGuiOverlayEvent.Pre event) {
        if (event.getOverlay() != VanillaGuiOverlay.FOOD_LEVEL.type() || SiegeWeaponControls.getOperatedWeapon() == null)
            return;

        event.setCanceled(true);

        if (Minecraft.getInstance().gui instanceof ForgeGui gui)
            gui.rightHeight += FOOD_BAR_HEIGHT;
    }
}
