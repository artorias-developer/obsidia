package dev.artorias.obsidia.core.quilt.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Quilt implementation of {@link ObsidiaClientPlatform}, made of Fabric API facilities, which run on Quilt.
 */
public final class QuiltClientPlatform implements ObsidiaClientPlatform {
    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public QuiltClientPlatform() {
    }

    /**
     * Registers the key mapping with Fabric API.
     *
     * @param mapping the key mapping
     * @return the same key mapping
     */
    @Override
    public KeyMapping registerKeyMapping(KeyMapping mapping) {
        return KeyBindingHelper.registerKeyBinding(mapping);
    }

    /**
     * Reads the bound key with Fabric API.
     *
     * @param mapping the key mapping
     * @return the bound key, {@link InputConstants#UNKNOWN} if unbound
     */
    @Override
    public InputConstants.Key getBoundKey(KeyMapping mapping) {
        return KeyBindingHelper.getBoundKeyOf(mapping);
    }

    /**
     * Writes the payload and sends it on its channel with Fabric API.
     *
     * @param payload the payload
     */
    @Override
    public void sendToServer(ObsidiaPayload payload) {
        FriendlyByteBuf buf = PacketByteBufs.create();

        payload.write(buf);
        ClientPlayNetworking.send(payload.type().id(), buf);
    }
}
