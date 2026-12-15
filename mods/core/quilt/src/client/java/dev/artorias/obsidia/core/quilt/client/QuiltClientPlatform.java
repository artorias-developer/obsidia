package dev.artorias.obsidia.core.quilt.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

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
     * Sends the payload with Fabric API.
     *
     * @param payload the payload
     */
    @Override
    public void sendToServer(CustomPacketPayload payload) {
        ClientPlayNetworking.send(payload);
    }

    /**
     * Registers a global receiver with Fabric API; it runs the handler on the client thread.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload
     * @param <T>     payload class
     */
    @Override
    public <T extends CustomPacketPayload> void registerClientReceiver(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type, (payload, context) -> handler.accept(payload));
    }

    /**
     * Registers the screen with vanilla's registration, which Fabric API opens to mods.
     *
     * @param type    the menu type
     * @param factory creates the screen of a menu
     * @param <M>     menu class
     * @param <U>     screen class
     */
    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(MenuType<? extends M> type,
                                                                                                        MenuScreenFactory<M, U> factory) {
        MenuScreens.register(type, factory::create);
    }
}
