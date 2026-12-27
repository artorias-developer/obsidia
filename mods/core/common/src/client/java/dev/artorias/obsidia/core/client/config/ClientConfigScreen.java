package dev.artorias.obsidia.core.client.config;

import dev.artorias.obsidia.core.ObsidiaCore;
import dev.artorias.obsidia.core.config.ConfigFile;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/**
 * Screen of the client settings of a mod ({@link ClientConfig}), which work on every server. The same for every mod, so its
 * texts belong to the core.
 */
final class ClientConfigScreen extends ConfigScreen<ClientConfig> {
    /**
     * Creates the screen.
     *
     * @param parent screen to return to when this one is closed
     * @param modId  id of the mod
     * @param file   client settings file of the mod
     */
    ClientConfigScreen(@Nullable Screen parent, String modId, ConfigFile<ClientConfig> file) {
        super(parent, modId, "client", "config." + ObsidiaCore.MOD_ID + ".", file);
    }

    /**
     * Tells that a remote server has no say in these settings.
     *
     * @return false
     */
    @Override
    boolean isReadByServer() {
        return false;
    }

    /**
     * Adds the hints section: whether they are shown and where.
     */
    @Override
    protected void addSettings() {
        addSection("hints");
        addToggle("hints.shown", config -> config.hints, (config, value) -> config.hints = value);
        addChoice("hints.position", HintPosition.values(), position -> Component.translatable(position.getTranslationKey()),
                config -> config.hintsPosition, (config, value) -> config.hintsPosition = value);
    }
}
