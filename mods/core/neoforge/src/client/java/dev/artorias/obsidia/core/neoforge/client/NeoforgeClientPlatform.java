package dev.artorias.obsidia.core.neoforge.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.client.mixin.KeyMappingAccessor;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.core.neoforge.NeoforgePlatform;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * NeoForge implementation of {@link ObsidiaClientPlatform}. NeoForge takes key mappings and menu screens only in events of its own,
 * so they are kept here until those come.
 */
public final class NeoforgeClientPlatform implements ObsidiaClientPlatform {
    private static final List<KeyMapping> KEY_MAPPINGS = new ArrayList<>();
    private static final List<Consumer<RegisterMenuScreensEvent>> MENU_SCREENS = new ArrayList<>();

    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public NeoforgeClientPlatform() {
    }

    /**
     * Keeps the key mapping for the registration event of NeoForge and puts its category after the others in the controls menu, as
     * NeoForge leaves the categories of mods without a place.
     *
     * @param mapping the key mapping
     * @return the same key mapping
     */
    @Override
    public KeyMapping registerKeyMapping(KeyMapping mapping) {
        Map<String, Integer> order = KeyMappingAccessor.obsidia$getCategorySortOrder();

        if (!order.containsKey(mapping.getCategory()))
            order.put(mapping.getCategory(), Collections.max(order.values()) + 1);

        KEY_MAPPINGS.add(mapping);
        return mapping;
    }

    /**
     * Reads the bound key, which NeoForge opens to mods.
     *
     * @param mapping the key mapping
     * @return the bound key, {@link InputConstants#UNKNOWN} if unbound
     */
    @Override
    public InputConstants.Key getBoundKey(KeyMapping mapping) {
        return mapping.getKey();
    }

    /**
     * Sends the payload with NeoForge.
     *
     * @param payload the payload
     */
    @Override
    public void sendToServer(CustomPacketPayload payload) {
        PacketDistributor.sendToServer(payload);
    }

    /**
     * Sets the handler of the payload, which runs on the client thread.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload
     * @param <T>     payload class
     */
    @Override
    public <T extends CustomPacketPayload> void registerClientReceiver(CustomPacketPayload.Type<T> type, Consumer<T> handler) {
        NeoforgePlatform.setClientReceiver(type, handler);
    }

    /**
     * Keeps the screen for the registration event of NeoForge.
     *
     * @param type    the menu type
     * @param factory creates the screen of a menu
     * @param <M>     menu class
     * @param <U>     screen class
     */
    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(MenuType<? extends M> type,
                                                                                                        MenuScreenFactory<M, U> factory) {
        MENU_SCREENS.add(event -> event.register(type, factory::create));
    }

    /**
     * Registers the key mappings of all Obsidia mods.
     *
     * @param event the registration event
     */
    static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        KEY_MAPPINGS.forEach(event::register);
    }

    /**
     * Registers the menu screens of all Obsidia mods.
     *
     * @param event the registration event
     */
    static void registerMenuScreens(RegisterMenuScreensEvent event) {
        MENU_SCREENS.forEach(screen -> screen.accept(event));
    }
}
