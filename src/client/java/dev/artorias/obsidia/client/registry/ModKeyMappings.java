package dev.artorias.obsidia.client.registry;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * Client registry of the mod's key mappings (reload and fire), shown under the Obsidia category of the controls menu.
 */
public final class ModKeyMappings {
    /**
     * Translation key prefix of every Obsidia key mapping; also tells them apart from vanilla ones.
     */
    public static final String PREFIX = "key.obsidia.";
    /**
     * Translation key of the Obsidia category in the controls menu.
     */
    public static final String CATEGORY = "key.categories.obsidia";

    /**
     * Starts drawing the operated weapon, R by default.
     */
    public static final KeyMapping RELOAD = register("reload", GLFW.GLFW_KEY_R);
    /**
     * Fires the operated weapon, F by default.
     */
    public static final KeyMapping FIRE = register("fire", GLFW.GLFW_KEY_F);

    /**
     * Prevents instantiation; the class only holds static key mappings.
     */
    private ModKeyMappings() {
    }

    /**
     * Registers a key mapping shown in Options → Controls → Key Binds under the Obsidia category.
     *
     * @param name       mapping name, appended to {@link #PREFIX} to form the translation key
     * @param defaultKey GLFW key code bound by default
     * @return the registered key mapping
     */
    private static KeyMapping register(String name, int defaultKey) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(PREFIX + name, InputConstants.Type.KEYSYM, defaultKey, CATEGORY));
    }

    /**
     * Forces class loading so the key mappings are registered before the options are loaded.
     */
    public static void init() {
    }
}
