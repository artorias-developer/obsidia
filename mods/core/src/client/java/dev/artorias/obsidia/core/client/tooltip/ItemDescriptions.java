package dev.artorias.obsidia.core.client.tooltip;

import dev.artorias.obsidia.core.ObsidiaCore;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.CommonLifecycleEvents;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.ResourceReloadListenerKeys;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Shows a short description under the name of every Obsidia item. The text is data: an item of any Obsidia mod gets
 * a description as soon as its mod's lang files have the key {@code <item translation key>.desc}
 * (e.g. {@code item.obsidia_siege.ballista.desc}); items without that key keep the vanilla tooltip. The wrapped lines
 * of each item are built once and cached, so a tooltip shown every frame only inserts them; the cache is cleared when
 * resources reload, which also happens when the language changes, and when tags are synced, because extra lines added
 * by mods through {@link #addExtraLines} may list the items of a tag.
 */
public final class ItemDescriptions {
    private static final String NAMESPACE_PREFIX = "obsidia_";
    private static final String KEY_SUFFIX = ".desc";
    private static final int MAX_LINE_WIDTH = 200;
    private static final ResourceLocation RELOAD_LISTENER_ID = ObsidiaCore.REGISTRAR.id("item_descriptions");
    private static final Map<Item, List<Component>> DESCRIPTIONS = new ConcurrentHashMap<>();
    private static final List<Function<Item, List<Component>>> EXTRA_LINES = new CopyOnWriteArrayList<>();

    /**
     * Prevents instantiation; the class only holds static logic.
     */
    private ItemDescriptions() {
    }

    /**
     * Registers the tooltip callback, the resource reload listener and the tag sync listener that clear the cache;
     * called once from the core client initializer.
     */
    public static void init() {
        ItemTooltipCallback.EVENT.register(ItemDescriptions::appendDescription);
        ResourceManagerHelper.get(PackType.CLIENT_RESOURCES).registerReloadListener(new CacheReloadListener());
        CommonLifecycleEvents.TAGS_LOADED.register((registries, client) -> DESCRIPTIONS.clear());
    }

    /**
     * Adds a source of extra lines shown below the description of Obsidia items, such as the ammo a siege weapon
     * accepts. The lines are cached with the description, so the source runs once per item until resources reload or
     * tags are synced. Called from a client initializer.
     *
     * @param source returns the styled lines to show for an item, or an empty list for none
     */
    public static void addExtraLines(Function<Item, List<Component>> source) {
        EXTRA_LINES.add(source);
    }

    /**
     * Inserts the item's cached description right below its name. Called every frame while a tooltip is shown, and
     * by recipe viewers from their own threads, hence the concurrent cache.
     *
     * @param stack   hovered item stack
     * @param context unused
     * @param flag    unused
     * @param lines   tooltip lines built so far; the first one is the item name
     */
    private static void appendDescription(ItemStack stack, Item.TooltipContext context, TooltipFlag flag,
                                          List<Component> lines) {
        if (lines.isEmpty())
            return;

        List<Component> description = DESCRIPTIONS.computeIfAbsent(stack.getItem(), ItemDescriptions::buildDescription);

        for (int line = 0; line < description.size(); line++) {
            lines.add(line + 1, description.get(line));
        }
    }

    /**
     * Builds the description lines of an item: its {@code .desc} text in gray, wrapped to {@code MAX_LINE_WIDTH}
     * pixels because vanilla tooltips never wrap long lines, followed by the lines of every source added with
     * {@link #addExtraLines}. Items of other mods are skipped by their registry namespace, so a {@code .desc} key of
     * another mod is never picked up.
     *
     * @param item item to describe
     * @return the description lines, empty when the item has none
     */
    private static List<Component> buildDescription(Item item) {
        if (!BuiltInRegistries.ITEM.getKey(item).getNamespace().startsWith(NAMESPACE_PREFIX))
            return List.of();

        List<Component> description = new ArrayList<>();
        String key = item.getDescriptionId() + KEY_SUFFIX;

        if (I18n.exists(key)) {
            List<FormattedText> wrapped = Minecraft.getInstance().font.getSplitter()
                    .splitLines(Component.translatable(key), MAX_LINE_WIDTH, Style.EMPTY);

            for (FormattedText line : wrapped) {
                description.add(Component.literal(line.getString()).withStyle(ChatFormatting.GRAY));
            }
        }

        for (Function<Item, List<Component>> source : EXTRA_LINES) {
            description.addAll(source.apply(item));
        }

        return List.copyOf(description);
    }

    /**
     * Clears the cached descriptions after the languages are reloaded, so a new language or resource pack shows its
     * own texts.
     */
    private static final class CacheReloadListener implements SimpleSynchronousResourceReloadListener {
        /**
         * Creates the listener.
         */
        private CacheReloadListener() {
        }

        /**
         * Returns the id of the listener.
         *
         * @return {@code obsidia_core:item_descriptions}
         */
        @Override
        public ResourceLocation getFabricId() {
            return RELOAD_LISTENER_ID;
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
            DESCRIPTIONS.clear();
        }
    }
}
