package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.platform.ObsidiaPlatform;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;

/**
 * The single Obsidia creative mode tab shared by all Obsidia mods. Mods do not register tabs of their own; they put
 * their items here with {@link #add}, each into its {@link Section}. The tab shows the sections in their declaration
 * order and the mods within a section in {@link ModOrder}, whatever order the mods load in.
 */
public final class ObsidiaCreativeTab {
    /**
     * Registry key of the tab.
     */
    public static final ResourceKey<CreativeModeTab> KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ObsidiaCore.REGISTRAR.id("obsidia"));

    /**
     * Items of every section, in the order they were added.
     */
    private static final Map<Section, List<ItemLike>> ITEMS = new EnumMap<>(Section.class);

    /**
     * The tab. It has no icon item: the client draws the Obsidia emblem sprite on its button
     * ({@code CreativeModeInventoryScreenMixin}).
     */
    public static final CreativeModeTab TAB = ObsidiaCore.REGISTRAR.register(BuiltInRegistries.CREATIVE_MODE_TAB,
            KEY.location().getPath(),
            ObsidiaPlatform.INSTANCE.creativeTabBuilder()
                    .title(Component.translatable("itemGroup." + ObsidiaCore.MOD_ID))
                    .displayItems((parameters, output) -> {
                        for (Section section : Section.values()) {
                            ITEMS.getOrDefault(section, List.of()).stream()
                                    .sorted(Comparator.comparing(ObsidiaCreativeTab::getModId, ModOrder.COMPARATOR))
                                    .forEach(output::accept);
                        }
                    })
                    .build());

    /**
     * Groups of items in the tab, listed in display order.
     */
    public enum Section {
        /**
         * Guide books, the first item of every mod.
         */
        GUIDES,
        /**
         * Crafting materials and parts.
         */
        MATERIALS,
        /**
         * Tools.
         */
        TOOLS,
        /**
         * Items that place or summon an entity, such as siege weapons.
         */
        SPAWN_ITEMS,
        /**
         * Ammo and other projectiles.
         */
        AMMO,
        /**
         * Blocks and torture devices, such as the cage and the shackles.
         */
        BLOCKS
    }

    /**
     * Prevents instantiation; the class only holds the tab and its API.
     */
    private ObsidiaCreativeTab() {
    }

    /**
     * Returns the mod an item belongs to.
     *
     * @param item the item
     * @return namespace of its id
     */
    private static String getModId(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem()).getNamespace();
    }

    /**
     * Adds items to the end of a section of the tab. Within a section the items of one mod keep the order of the
     * calls and of the arguments.
     *
     * @param section section the items belong to
     * @param items   items to show in the tab
     */
    public static void add(Section section, ItemLike... items) {
        ITEMS.computeIfAbsent(section, key -> new ArrayList<>()).addAll(List.of(items));
    }

    /**
     * Forces class loading so the tab is registered during mod initialization.
     */
    public static void init() {
    }
}
