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

        return mapping.getTranslatedKeyMessage();
    }
}
