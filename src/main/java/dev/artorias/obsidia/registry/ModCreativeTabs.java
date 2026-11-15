package dev.artorias.obsidia.registry;

import dev.artorias.obsidia.Obsidia;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;

/**
 * Registry of the Obsidia creative mode tab holding all mod items.
 */
public final class ModCreativeTabs {
    /**
     * Creative tab with all mod items. It has no icon item: the client draws the mod emblem sprite on its button
     * ({@code CreativeModeInventoryScreenMixin}).
     */
    public static final CreativeModeTab OBSIDIA = Registry.register(
            BuiltInRegistries.CREATIVE_MODE_TAB,
            Obsidia.id("obsidia"),
            FabricItemGroup.builder()
                    .title(Component.translatable("itemGroup.obsidia"))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.WOODEN_BEAM);
                        output.accept(ModItems.IRON_RING);
                        output.accept(ModItems.BALLISTA);
                        output.accept(ModItems.CANNON);
                        output.accept(ModItems.BALLISTA_ARROW);
                        output.accept(ModItems.CANNON_BALL);
                    })
                    .build()
    );

    /**
     * Prevents instantiation; the class only holds static registrations.
     */
    private ModCreativeTabs() {
    }

    /**
     * Forces class loading so the static registrations run during mod initialization.
     */
    public static void init() {
    }
}
