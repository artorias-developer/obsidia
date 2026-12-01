package dev.artorias.obsidia.core.client.platform;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.platform.Services;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client-only services of the mod loader that the common code of Obsidia mods needs. Each loader part of the core
 * implements it and names the implementation in {@code META-INF/services}.
 */
public interface ObsidiaClientPlatform {
    /**
     * Implementation of the running loader.
     */
    ObsidiaClientPlatform INSTANCE = Services.load(ObsidiaClientPlatform.class);

    /**
     * Registers a key mapping so it shows in the controls screen and is saved with the options.
     *
     * @param mapping the key mapping
     * @return the same key mapping
     */
    KeyMapping registerKeyMapping(KeyMapping mapping);

    /**
     * Returns the key a key mapping is currently bound to.
     *
     * @param mapping the key mapping
     * @return the bound key, {@link InputConstants#UNKNOWN} if unbound
     */
    InputConstants.Key getBoundKey(KeyMapping mapping);

    /**
     * Sends a client-to-server play payload to the server the client is connected to.
     *
     * @param payload the payload
     */
    void sendToServer(CustomPacketPayload payload);
}
