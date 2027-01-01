package dev.artorias.obsidia.core.neoforge;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Runs the initializers of Obsidia mods at the moment NeoForge lets mods register content. Common code registers
 * everything from one initializer, like on the other loaders. NeoForge opens all registries at once and then posts one
 * event per registry, in which the mods follow their dependencies, so the whole initializer runs in the event of the blocks
 * and the one of the client in the later event of the items.
 */
public final class NeoforgeInit {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private NeoforgeInit() {
    }

    /**
     * Runs the common initializer of a mod while the registries are open.
     *
     * @param bus  event bus of the mod
     * @param init the initializer
     */
    public static void common(IEventBus bus, Runnable init) {
        on(bus, Registries.BLOCK, init);
    }

    /**
     * Runs the client initializer of a mod after the common initializers of all Obsidia mods.
     *
     * @param bus  event bus of the mod
     * @param init the initializer
     */
    public static void client(IEventBus bus, Runnable init) {
        on(bus, Registries.ITEM, init);
    }

    /**
     * Runs an initializer in the registration event of a registry.
     *
     * @param bus      event bus of the mod
     * @param registry key of the registry
     * @param init     the initializer
     */
    private static void on(IEventBus bus, ResourceKey<?> registry, Runnable init) {
        bus.addListener(RegisterEvent.class, event -> {
            if (event.getRegistryKey() == registry)
                init.run();
        });
    }
}
