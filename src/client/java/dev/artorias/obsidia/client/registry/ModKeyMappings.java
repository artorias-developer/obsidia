package dev.artorias.obsidia.client.registry;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
	public static final String PREFIX = "key.obsidia.";
	public static final String CATEGORY = "key.categories.obsidia";

	public static final KeyMapping RELOAD = register("reload", GLFW.GLFW_KEY_R);
	public static final KeyMapping FIRE = register("fire", GLFW.GLFW_KEY_F);

	private ModKeyMappings() {}

	/**
	 * Registers a key mapping shown in Options → Controls → Key Binds under the Obsidia category.
	 */
	private static KeyMapping register(String name, int defaultKey) {
		return KeyBindingHelper.registerKeyBinding(new KeyMapping(PREFIX + name, InputConstants.Type.KEYSYM, defaultKey, CATEGORY));
	}

	/**
	 * Forces class loading so the key mappings are registered before the options are loaded.
	 */
	public static void init() {}
}
