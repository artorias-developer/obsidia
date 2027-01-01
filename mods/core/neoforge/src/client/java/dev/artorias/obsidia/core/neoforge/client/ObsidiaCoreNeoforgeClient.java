package dev.artorias.obsidia.core.neoforge.client;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.render.BlockOutlines;
import dev.artorias.obsidia.core.client.tooltip.ItemDescriptions;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderHighlightEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * NeoForge client entrypoint of the core: registers client features shared by every Obsidia mod.
 */
@Mod(value = ObsidiaCore.MOD_ID, dist = Dist.CLIENT)
public class ObsidiaCoreNeoforgeClient {
    /**
     * Registers the key mappings and menu screens of all Obsidia mods, the item descriptions shown in tooltips, clearing their cache
     * when resources reload and when tags are synced, and the block outlines. Finds the hints on the screen once per tick
     * ({@link ActionHints}) and draws them as a layer over the hotbar, as NeoForge draws the HUD in layers and no longer calls the
     * vanilla method the common mixin hooks.
     *
     * @param bus event bus of the mod
     */
    public ObsidiaCoreNeoforgeClient(IEventBus bus) {
        bus.addListener(NeoforgeClientPlatform::registerKeyMappings);
        bus.addListener(NeoforgeClientPlatform::registerMenuScreens);
        bus.addListener(RegisterClientReloadListenersEvent.class, event ->
                event.registerReloadListener((ResourceManagerReloadListener) manager -> ItemDescriptions.clearCache()));
        bus.addListener(RegisterGuiLayersEvent.class, event -> event.registerAbove(VanillaGuiLayers.SPECTATOR_TOOLTIP,
                ObsidiaCore.REGISTRAR.id("action_hints"), (graphics, deltaTracker) -> {
                    if (!Minecraft.getInstance().options.hideGui)
                        ActionHints.render(graphics);
                }));
        NeoForge.EVENT_BUS.addListener(ItemTooltipEvent.class, event ->
                ItemDescriptions.appendDescription(event.getItemStack(), event.getContext(), event.getFlags(), event.getToolTip()));
        NeoForge.EVENT_BUS.addListener(TagsUpdatedEvent.class, event -> ItemDescriptions.clearCache());
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, event -> ActionHints.tick(Minecraft.getInstance()));
        NeoForge.EVENT_BUS.addListener(RenderHighlightEvent.Block.class, event -> {
            if (!BlockOutlines.shouldDraw(Minecraft.getInstance().level, event.getTarget()))
                event.setCanceled(true);
        });
    }
}
