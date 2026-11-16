package dev.artorias.obsidia.core.api;

import dev.artorias.obsidia.core.ObsidiaCore;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.ItemLike;

/**
 * The single Obsidia creative mode tab shared by all Obsidia mods. Mods do not register tabs of their own; they put
 * their items here with {@link #add}, in the order the items should appear.
 */
public final class ObsidiaCreativeTab {
    /**
     * Registry key of the tab.
     */
    public static final ResourceKey<CreativeModeTab> KEY =
            ResourceKey.create(Registries.CREATIVE_MODE_TAB, ObsidiaCore.REGISTRAR.id("obsidia"));
    /**
     * The tab. It has no icon item: the client draws the Obsidia emblem sprite on its button
     * ({@code CreativeModeInventoryScreenMixin}).
     */
    public static final CreativeModeTab TAB = ObsidiaCore.REGISTRAR.register(BuiltInRegistries.CREATIVE_MODE_TAB,
            KEY.location().getPath(),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup." + ObsidiaCore.MOD_ID))
                    .build());

    /**
     * Prevents instantiation; the class only holds the tab and its API.
     */
    private ObsidiaCreativeTab() {
    }

    /**
     * Adds items to the end of the tab. Each call appends after the items added by earlier calls, so a mod calls it
     * once from its initializer with all its items in display order.
     *
     * @param items items to show in the tab
     */
    public static void add(ItemLike... items) {
        ItemLike[] copy = items.clone();

        ItemGroupEvents.modifyEntriesEvent(KEY).register(entries -> {
            for (ItemLike item : copy)
                entries.accept(item);
        });
    }

    /**
     * Forces class loading so the tab is registered during mod initialization.
     */
    public static void init() {
    }
}
