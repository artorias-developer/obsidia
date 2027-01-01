package dev.artorias.obsidia.core.forge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistry;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryManager;

/**
 * Runs the initializers of Obsidia mods at the moment Forge lets mods register content. Common code registers everything
 * from one initializer, like on the other loaders, while Forge posts one event per registry and opens only that registry for it. So the
 * whole initializer runs in the event of the blocks with all registries open, and the one of the client in the later event of the items.
 */
public final class ForgeInit {
    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private ForgeInit() {
    }

    /**
     * Runs the common initializer of a mod while the registries are open.
     *
     * @param bus  event bus of the mod
     * @param init the initializer
     */
    public static void common(IEventBus bus, Runnable init) {
        on(bus, Registries.BLOCK, () -> withOpenRegistries(init));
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
     * Listens to an event whose class is given, as Forge cannot always tell it from a lambda.
     *
     * @param bus      event bus that posts the event
     * @param type     class of the event
     * @param listener takes the event
     * @param <T>      type of the event
     */
    public static <T extends Event> void listen(IEventBus bus, Class<T> type, Consumer<T> listener) {
        bus.addListener(EventPriority.NORMAL, false, type, listener);
    }

    /**
     * Runs an initializer in the registration event of a registry.
     *
     * @param bus      event bus of the mod
     * @param registry key of the registry
     * @param init     the initializer
     */
    private static void on(IEventBus bus, ResourceKey<?> registry, Runnable init) {
        listen(bus, RegisterEvent.class, event -> {
            if (event.getRegistryKey() == registry)
                init.run();
        });
    }

    /**
     * Runs an initializer with every registry of Forge open and closes the ones that were closed again.
     *
     * @param init the initializer
     */
    private static void withOpenRegistries(Runnable init) {
        List<ForgeRegistry<?>> closed = new ArrayList<>();

        for (ResourceLocation id : BuiltInRegistries.REGISTRY.keySet()) {
            ForgeRegistry<?> registry = RegistryManager.ACTIVE.getRegistry(id);

            if (registry != null && registry.isLocked())
                closed.add(registry);
        }

        closed.forEach(ForgeRegistry::unfreeze);

        try {
            init.run();
        } finally {
            closed.forEach(ForgeRegistry::freeze);
        }
    }
}
