package dev.artorias.obsidia.siege.client.registry;

import dev.artorias.obsidia.core.client.api.ObsidiaKeyMappings;
import dev.artorias.obsidia.siege.ObsidiaSiege;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

/**
 * Client registry of the mod's key mappings (reload, fire and the seat keys), shown under the Obsidia category of the controls menu.
 */
public final class ModKeyMappings {
    /**
     * Starts drawing the operated weapon, R by default.
     */
    public static final KeyMapping RELOAD = ObsidiaKeyMappings.register(ObsidiaSiege.MOD_ID, "reload", GLFW.GLFW_KEY_R);
    /**
     * Fires the operated weapon, F by default.
     */
    public static final KeyMapping FIRE = ObsidiaKeyMappings.register(ObsidiaSiege.MOD_ID, "fire", GLFW.GLFW_KEY_F);
    /**
     * Moves the passenger to the seat on the left in the HUD, A by default (shared with strafing left, which siege
     * weapons ignore).
     */
    public static final KeyMapping SEAT_LEFT = ObsidiaKeyMappings.register(ObsidiaSiege.MOD_ID, "seat_left", GLFW.GLFW_KEY_A);
    /**
     * Moves the passenger to the seat on the right in the HUD, D by default (shared with strafing right, which siege
     * weapons ignore).
     */
    public static final KeyMapping SEAT_RIGHT = ObsidiaKeyMappings.register(ObsidiaSiege.MOD_ID, "seat_right", GLFW.GLFW_KEY_D);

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
