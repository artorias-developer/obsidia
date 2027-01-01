package dev.artorias.obsidia.core.forge.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.client.mixin.KeyMappingAccessor;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import dev.artorias.obsidia.core.forge.ForgePlatform;
import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ServerboundCustomPayloadPacket;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

/**
 * Forge implementation of {@link ObsidiaClientPlatform}. Forge takes key mappings only in an event of its own and menu screens
 * only during the setup of the client,
 * so they are kept here until those come.
 */
public final class ForgeClientPlatform implements ObsidiaClientPlatform {
    private static final List<KeyMapping> KEY_MAPPINGS = new ArrayList<>();
    private static final List<Runnable> MENU_SCREENS = new ArrayList<>();

    /**
     * Creates the implementation. The service loader instantiates it through {@code META-INF/services}.
     */
    public ForgeClientPlatform() {
    }

    /**
     * Keeps the key mapping for the registration event of Forge and puts its category after the others in the controls menu, as
     * Forge leaves the categories of mods without a place.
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
     * Reads the bound key, which Forge opens to mods.
     *
     * @param mapping the key mapping
     * @return the bound key, {@link InputConstants#UNKNOWN} if unbound
     */
    @Override
    public InputConstants.Key getBoundKey(KeyMapping mapping) {
        return mapping.getKey();
    }

    /**
     * Writes the payload and sends it on its channel.
     *
     * @param payload the payload
     */
    @Override
    public void sendToServer(ObsidiaPayload payload) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());

        payload.write(buf);
        Minecraft.getInstance().getConnection().send(new ServerboundCustomPayloadPacket(payload.type().id(), buf));
    }

    /**
     * Opens the channel of the payload; the payload is read on the network thread
     * and handled on the client thread.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload
     * @param <T>     payload class
     */
    @Override
    public <T extends ObsidiaPayload> void registerClientReceiver(PayloadType<T> type, Consumer<T> handler) {
        ForgePlatform.registerClientbound(type, handler);
    }

    /**
     * Keeps the screen for the setup of the client, which Forge runs for all mods at once.
     *
     * @param type    the menu type
     * @param factory creates the screen of a menu
     * @param <M>     menu class
     * @param <U>     screen class
     */
    @Override
    public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void registerMenuScreen(MenuType<? extends M> type,
                                                                                                        MenuScreenFactory<M, U> factory) {
        MENU_SCREENS.add(() -> MenuScreens.register(type, factory::create));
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
     * Registers the menu screens of all Obsidia mods on the client thread, as the list of vanilla is not made for several.
     *
     * @param event the setup of the client
     */
    static void registerMenuScreens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MENU_SCREENS.forEach(Runnable::run));
    }
}
