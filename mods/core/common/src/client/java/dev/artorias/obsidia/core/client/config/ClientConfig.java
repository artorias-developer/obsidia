package dev.artorias.obsidia.core.client.config;

import dev.artorias.obsidia.core.config.ConfigFile;
import dev.artorias.obsidia.core.config.ModConfig;

/**
 * Settings of one mod that each player chooses for themselves, stored in {@code config/<mod id>-client.json}. Read by the
 * client only, also on a remote server, and never created on a dedicated server; everything that decides the game stays
 * in the settings of the server.
 */
public final class ClientConfig implements ModConfig {
    /**
     * Whether the hints of the mod are shown.
     */
    public boolean hints = true;
    /**
     * Where the hints of the mod are shown.
     */
    public HintPosition hintsPosition = HintPosition.BOTTOM_RIGHT;

    /**
     * Creates settings with default values. Also used by Gson when reading the file.
     */
    public ClientConfig() {
    }

    /**
     * Creates the client settings file of a mod, which its client initializer loads.
     *
     * @param modId id of the mod
     * @return the file with default settings in effect
     */
    public static ConfigFile<ClientConfig> createFile(String modId) {
        return new ConfigFile<>(modId + "-client", ClientConfig.class, ClientConfig::new);
    }

    /**
     * Replaces a missing or unknown position with the default.
     */
    @Override
    public void validate() {
        if (this.hintsPosition == null)
            this.hintsPosition = HintPosition.BOTTOM_RIGHT;
    }
}
