package dev.artorias.obsidia.core.neoforge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.world.entity.Entity;

/**
 * Tells Obsidia mods which entities a server level starts to track. The join event of NeoForge comes earlier, also for
 * entities of chunks that are not loaded far enough to hold them, which then never leave the level.
 */
public final class ServerEntityLoads {
    private static final List<Consumer<Entity>> LISTENERS = new ArrayList<>();

    /**
     * Prevents instantiation; the class only holds static helpers.
     */
    private ServerEntityLoads() {
    }

    /**
     * Adds a listener. Called while the mods are constructed or initialized, never later.
     *
     * @param listener takes every entity a server level starts to track
     */
    public static synchronized void register(Consumer<Entity> listener) {
        LISTENERS.add(listener);
    }

    /**
     * Passes an entity to the listeners.
     *
     * @param entity the entity the level has started to track
     */
    public static void fire(Entity entity) {
        for (int i = 0; i < LISTENERS.size(); i++) {
            LISTENERS.get(i).accept(entity);
        }
    }
}
