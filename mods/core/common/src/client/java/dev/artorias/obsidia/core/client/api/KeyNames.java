package dev.artorias.obsidia.core.client.api;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/**
 * Names of the keys the player has bound, for texts that explain the controls.
 */
public final class KeyNames {
    private static final Component RIGHT_MOUSE = Component.translatable("hint.obsidia_core.right_mouse");
    private static final Component LEFT_MOUSE = Component.translatable("hint.obsidia_core.left_mouse");

    /**
     * Prevents instantiation; the class only names keys.
     */
    private KeyNames() {
    }

    /**
     * Returns the name of the key bound to a mapping, short for the two main mouse buttons, whose vanilla names are long.
     * A letter of another script than Latin gives way to the one of the same key on the English layout: the game keeps
     * the letter of the layout that was on when a key was first shown, so the names would be a mix of both.
     *
     * @param mapping the mapping
     * @return the name
     */
    public static Component get(KeyMapping mapping) {
        InputConstants.Key key = ObsidiaClientPlatform.INSTANCE.getBoundKey(mapping);

        if (key.getType() == InputConstants.Type.MOUSE) {
            if (key.getValue() == GLFW.GLFW_MOUSE_BUTTON_RIGHT)
                return RIGHT_MOUSE;

            if (key.getValue() == GLFW.GLFW_MOUSE_BUTTON_LEFT)
                return LEFT_MOUSE;
        }

        Component name = mapping.getTranslatedKeyMessage();

        return key.getType() == InputConstants.Type.KEYSYM && isForeignLetter(name.getString())
                && key.getValue() > GLFW.GLFW_KEY_SPACE && key.getValue() <= GLFW.GLFW_KEY_GRAVE_ACCENT
                ? Component.literal(Character.toString(key.getValue())) : name;
    }

    /**
     * Checks whether a key name is a single letter of another script than Latin.
     *
     * @param name the name
     * @return whether it is such a letter
     */
    private static boolean isForeignLetter(String name) {
        return name.length() == 1 && Character.isLetter(name.charAt(0))
                && Character.UnicodeScript.of(name.charAt(0)) != Character.UnicodeScript.LATIN;
    }
}
