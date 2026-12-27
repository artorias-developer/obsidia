package dev.artorias.obsidia.torture.registry;

import dev.artorias.obsidia.torture.ObsidiaTorture;
import dev.artorias.obsidia.torture.capture.Lock;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * Registry of the mod's item data components.
 */
public final class ModDataComponents {
    /**
     * Lock a key or a pair of shackles is bound to; an item without it is not bound yet. Saved with the item and sent
     * to clients, which show its name in the tooltip.
     */
    public static final DataComponentType<Lock> LOCK = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "lock",
            DataComponentType.<Lock>builder().persistent(Lock.CODEC).networkSynchronized(Lock.STREAM_CODEC).build());
    /**
     * Keys on a key ring in the order they were hung; an empty ring has none. Saved with the item and sent to clients,
     * which list them in the tooltip and decide clicks with the ring.
     */
    public static final DataComponentType<ItemContainerContents> KEYS = ObsidiaTorture.REGISTRAR.register(BuiltInRegistries.DATA_COMPONENT_TYPE, "keys",
            DataComponentType.<ItemContainerContents>builder().persistent(ItemContainerContents.CODEC)
                    .networkSynchronized(ItemContainerContents.STREAM_CODEC).cacheEncoding().build());

    /**
     * Prevents instantiation; the class only holds the registered component types.
     */
    private ModDataComponents() {
    }

    /**
     * Loads the class, which registers the component types. Called by {@code ObsidiaTorture.init()} before the items.
     */
    public static void init() {
    }
}
