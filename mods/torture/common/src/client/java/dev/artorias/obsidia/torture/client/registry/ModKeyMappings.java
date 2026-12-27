package dev.artorias.obsidia.torture.client.registry;

import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.torture.ObsidiaTorture;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * Client registry of the mod's key mappings, shown under the mod's category of the controls menu.
 */
public final class ModKeyMappings {
    /**
     * Turns the lock while held in the lockpicking minigame, W by default (shared with walking forward, which does
     * nothing while a screen is open).
     */
    public static final KeyMapping TURN_LOCK = ObsidiaKeyMappings.register(ObsidiaTorture.MOD_ID, "turn_lock", GLFW.GLFW_KEY_W);

    /**
     * Searches the prisoner aimed at, R by default ({@code SearchKey}; shared with reloading a siege weapon, on which it
     * does nothing).
     */
    public static final KeyMapping SEARCH = ObsidiaKeyMappings.register(ObsidiaTorture.MOD_ID, "search", GLFW.GLFW_KEY_R);

    /**
     * Prevents instantiation; the class only holds static key mappings.
     */
    private ModKeyMappings() {
    }

    /**
     * Forces class loading so the key mappings are registered before the options are loaded.
     */
    public static void init() {
    }
}
