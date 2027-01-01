package dev.artorias.obsidia.core.forge.client;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.client.ScreenMessages;
import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.render.BlockOutlines;
import dev.artorias.obsidia.core.client.tooltip.ItemDescriptions;
import dev.artorias.obsidia.core.forge.ForgeInit;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderHighlightEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TagsUpdatedEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLConstructModEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/**
 * Forge client part of the core: registers client features shared by every Obsidia mod.
 */
@Mod.EventBusSubscriber(modid = ObsidiaCore.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ObsidiaCoreForgeClient {
    /**
     * Prevents instantiation; Forge calls the static listener.
     */
    private ObsidiaCoreForgeClient() {
    }

    /**
     * Registers the key mappings and menu screens of all Obsidia mods, the item descriptions shown in tooltips, clearing their cache
     * when resources reload and when tags are synced, and the block outlines. Finds the hints on the screen once per tick
     * ({@link ActionHints}) and draws them as an overlay over the hotbar, and leaves out a message above the hotbar while a window shows it
     * ({@link ScreenMessages}): Forge draws the HUD in overlays and no longer calls the vanilla method the common mixin hooks.
     *
     * @param construction the construction of the mod, which comes before every other event
     */
    @SubscribeEvent
    public static void construct(FMLConstructModEvent construction) {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        bus.addListener(ForgeClientPlatform::registerKeyMappings);
        bus.addListener(ForgeClientPlatform::registerMenuScreens);
        ForgeInit.listen(bus, RegisterClientReloadListenersEvent.class, event ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> ItemDescriptions.clearCache()));
        ForgeInit.listen(bus, RegisterGuiOverlaysEvent.class, event ->
                event.registerAbove(VanillaGuiOverlay.ITEM_NAME.id(), "action_hints", (gui, graphics, partialTick, width, height) -> {
                    if (!Minecraft.getInstance().options.hideGui)
                        ActionHints.render(graphics);
                }));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, RenderGuiOverlayEvent.Pre.class, event -> {
            if (event.getOverlay() == VanillaGuiOverlay.RECORD_OVERLAY.type() && ScreenMessages.isOverScreen())
                event.setCanceled(true);
        });
        ForgeInit.listen(MinecraftForge.EVENT_BUS, ItemTooltipEvent.class, event ->
                ItemDescriptions.appendDescription(event.getItemStack(), event.getFlags(), event.getToolTip()));
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TagsUpdatedEvent.class, event -> ItemDescriptions.clearCache());
        ForgeInit.listen(MinecraftForge.EVENT_BUS, TickEvent.ClientTickEvent.class, event -> {
            if (event.phase == TickEvent.Phase.END)
                ActionHints.tick(Minecraft.getInstance());
        });
        ForgeInit.listen(MinecraftForge.EVENT_BUS, RenderHighlightEvent.Block.class, event -> {
            if (!BlockOutlines.shouldDraw(Minecraft.getInstance().level, event.getTarget()))
                event.setCanceled(true);
        });
    }
}
