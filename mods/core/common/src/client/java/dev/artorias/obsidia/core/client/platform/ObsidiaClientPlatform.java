package dev.artorias.obsidia.core.client.platform;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.platform.Services;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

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
    void sendToServer(ObsidiaPayload payload);

    /**
     * Registers the client handler of a server-to-client payload, sent with
     * {@code ObsidiaNetworking.sendToPlayer}. The payload is read on the network thread; the handler runs on the client
     * thread.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload
     * @param <T>     payload class
     */
    <T extends ObsidiaPayload> void registerClientReceiver(PayloadType<T> type, Consumer<T> handler);

    /**
     * Gives a menu type its screen, which vanilla opens when the server opens the menu; vanilla keeps its own
     * registration private. Called at client initialization.
     *
     * @param type    the menu type
     * @param factory creates the screen of a menu
     * @param <M>     menu class
     * @param <U>     screen class
     */
    <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(MenuType<? extends M> type,
                                                                                                 MenuScreenFactory<M, U> factory);

    /**
     * Creates the screen of a menu.
     *
     * @param <M> menu class
     * @param <U> screen class
     */
    @FunctionalInterface
    interface MenuScreenFactory<M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> {
        /**
         * Creates the screen.
         *
         * @param menu      the menu
         * @param inventory the player's inventory
         * @param title     title sent by the server
         * @return the screen
         */
        U create(M menu, Inventory inventory, Component title);
    }
}
