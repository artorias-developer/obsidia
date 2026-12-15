package dev.artorias.obsidia.core.quilt.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.artorias.obsidia.core.api.ObsidiaPayload;
import dev.artorias.obsidia.core.api.PayloadType;
import dev.artorias.obsidia.core.client.platform.ObsidiaClientPlatform;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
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

    /**
     * Registers a global receiver of the payload channel with Fabric API; the payload is read on the network thread
     * and handled on the client thread.
     *
     * @param type    type of the payload
     * @param handler handler given the received payload
     * @param <T>     payload class
     */
    @Override
    public <T extends ObsidiaPayload> void registerClientReceiver(PayloadType<T> type, Consumer<T> handler) {
        ClientPlayNetworking.registerGlobalReceiver(type.id(), (minecraft, listener, buf, sender) -> {
            T payload = type.reader().apply(buf);

            minecraft.execute(() -> handler.accept(payload));
        });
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
