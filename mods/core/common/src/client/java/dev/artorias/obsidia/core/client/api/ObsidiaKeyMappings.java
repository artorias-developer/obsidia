package dev.artorias.obsidia.core.client.api;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.mixin.KeyMappingAccessor;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Key mappings of Obsidia mods, shown in the controls menu in one category per mod, the categories of all
 * Obsidia mods one after another.
 * <p>
 * Mappings registered here may share a key with a vanilla mapping (fire on F, which is also swap hands). Vanilla keeps
 * one mapping per physical key, so the vanilla mapping keeps that key ({@code KeyMappingMixin}) and an Obsidia
 * mapping is read with {@link #isPhysicallyDown} instead of vanilla click handling.
 */
public final class ObsidiaKeyMappings {
    private static final Set<KeyMapping> MAPPINGS = Collections.newSetFromMap(new IdentityHashMap<>());

    /**
     * Prevents instantiation; the class only holds the registration API.
     */
    private ObsidiaKeyMappings() {
    }

    /**
     * Registers a key mapping shown in Options, Controls, Key Binds under the category of its mod. Called from a
     * client initializer, before the options are loaded.
     *
     * @param modId      id of the registering mod, the namespace of the translation key {@code key.<modId>.<name>} and
     *                   the name of the category {@code key.categories.<modId>}
     * @param name       mapping name
     * @param defaultKey GLFW key code bound by default
     * @return the registered key mapping
     */
    public static KeyMapping register(String modId, String name, int defaultKey) {
        String category = "key.categories." + modId;

        placeCategory(category);

        KeyMapping mapping = ObsidiaClientPlatform.INSTANCE.registerKeyMapping(
                new KeyMapping("key." + modId + "." + name, InputConstants.Type.KEYSYM, defaultKey, category));

        MAPPINGS.add(mapping);
        return mapping;
    }

    /**
     * Places a new category right after the last Obsidia one and moves the categories behind it one position down, so
     * categories of other mods registered in between do not separate them. The first Obsidia category is left to the
     * loader, which puts it at the end.
     *
     * @param category translation key of the category
     */
    private static void placeCategory(String category) {
        Map<String, Integer> order = KeyMappingAccessor.obsidia$getCategorySortOrder();

        if (MAPPINGS.isEmpty() || order.containsKey(category))
            return;

        int last = MAPPINGS.stream().mapToInt(mapping -> order.get(mapping.getCategory())).max().getAsInt();

        order.replaceAll((other, position) -> position > last ? position + 1 : position);
        order.put(category, last + 1);
    }

    /**
     * Checks whether a mapping was registered through {@link #register}.
     *
     * @param mapping any key mapping
     * @return whether it is an Obsidia mapping
     */
    public static boolean isObsidiaMapping(KeyMapping mapping) {
        return MAPPINGS.contains(mapping);
    }

    /**
     * Reads the physical state of the key or mouse button bound to a mapping, bypassing vanilla click handling.
     *
     * @param minecraft the client instance, provides the window handle
     * @param mapping   key mapping whose bound key is checked
     * @return whether the key or mouse button bound to the mapping is held right now
     */
    public static boolean isPhysicallyDown(Minecraft minecraft, KeyMapping mapping) {
        InputConstants.Key key = ObsidiaClientPlatform.INSTANCE.getBoundKey(mapping);
        long window = minecraft.getWindow().getWindow();

        if (key.equals(InputConstants.UNKNOWN))
            return false;

        if (key.getType() == InputConstants.Type.MOUSE)
            return GLFW.glfwGetMouseButton(window, key.getValue()) == GLFW.GLFW_PRESS;

        return InputConstants.isKeyDown(window, key.getValue());
    }
}
