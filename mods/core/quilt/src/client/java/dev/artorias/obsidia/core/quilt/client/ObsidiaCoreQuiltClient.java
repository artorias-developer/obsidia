package dev.artorias.obsidia.core.quilt.client;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.client.api.ActionHints;
import dev.artorias.obsidia.core.client.render.BlockOutlines;
import dev.artorias.obsidia.core.client.tooltip.ItemDescriptions;
import dev.artorias.obsidia.core.model.ShapedEntities;
import java.util.Collection;
import java.util.Set;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourceReloadListenerKeys;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Quilt client initializer of the core: registers client features shared by every Obsidia mod. Quilt Loader runs the
 * {@code client} entrypoints with this interface; the events are those of Fabric API, which runs on Quilt.
 */
@SuppressWarnings("deprecation")
public class ObsidiaCoreQuiltClient implements ClientModInitializer {
    private static final ResourceLocation DESCRIPTIONS_RELOAD_LISTENER_ID = ObsidiaCore.REGISTRAR.id("item_descriptions");

    /**
     * Creates the initializer. Quilt instantiates it through the {@code client} entrypoint in {@code quilt.mod.json}.
     */
    public ObsidiaCoreQuiltClient() {
    }

    /**
     * Registers the item descriptions shown in tooltips, clearing their cache when resources reload and when tags are
     * synced, and marks the chunks of the shaped entities loaded into the client level, removing the marks of unloaded
     * ones, see {@link ShapedEntities}. Finds the hints on the screen once per tick ({@link ActionHints}).
     */
    @Override
    public void onInitializeClient() {
        ItemTooltipCallback.EVENT.register(ItemDescriptions::appendDescription);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new DescriptionsReloadListener());
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> ItemDescriptions.clearCache());
        ClientEntityEvents.ENTITY_LOAD.register(ShapedEntities::onLoad);
        ClientEntityEvents.ENTITY_UNLOAD.register(ShapedEntities::onUnload);
        ClientTickEvents.END_CLIENT_TICK.register(ActionHints::tick);
        WorldRenderEvents.BEFORE_BLOCK_OUTLINE.register((context, hit) -> BlockOutlines.shouldDraw(context.world(), hit));
    }

    /**
     * Clears the cached item descriptions after the languages are reloaded, so a new language or resource pack shows
     * its own texts.
     */
    private static final class DescriptionsReloadListener implements SimpleSynchronousResourceReloadListener {
        /**
         * Creates the listener.
         */
        private DescriptionsReloadListener() {
        }

        /**
         * Returns the id of the listener.
         *
         * @return {@code obsidia_core:item_descriptions}
         */
        @Override
        public ResourceLocation getFabricId() {
            return DESCRIPTIONS_RELOAD_LISTENER_ID;
        }

        /**
         * Runs the listener after the languages, whose texts the descriptions are made of.
         *
         * @return the id of the vanilla language listener
         */
        @Override
        public Collection<ResourceLocation> getFabricDependencies() {
            return Set.of(ResourceReloadListenerKeys.LANGUAGES);
        }

        /**
         * Clears the cache; the descriptions are built again the next time they are shown.
         *
         * @param manager reloaded resources, unused
         */
        @Override
        public void onResourceManagerReload(ResourceManager manager) {
            ItemDescriptions.clearCache();
        }
    }
}
