package dev.artorias.obsidia.core.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.artorias.obsidia.core.api.LockedPassengers;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Leaves out the "press sneak to dismount" hint and its narration when the local player gets on a vehicle they are
 * locked on ({@link LockedPassengers}), since the sneak key does nothing there.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ClientPacketListenerMixin() {
    }

    /**
     * Shows the dismount hint only to a passenger that can get off.
     *
     * @param gui      the in-game GUI
     * @param message  the hint
     * @param animate  whether the text shimmers
     * @param original vanilla's call
     */
    @WrapOperation(method = "handleSetEntityPassengersPacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/Gui;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void obsidia$hideLockedHint(Gui gui, Component message, boolean animate, Operation<Void> original) {
        if (!obsidia$isLocalPlayerLocked())
            original.call(gui, message, animate);
    }

    /**
     * Narrates the dismount hint only to a passenger that can get off.
     *
     * @param narrator the narrator
     * @param message  the hint
     * @param original vanilla's call
     */
    @WrapOperation(method = "handleSetEntityPassengersPacket", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/GameNarrator;sayNow(Lnet/minecraft/network/chat/Component;)V"))
    private void obsidia$muteLockedHint(GameNarrator narrator, Component message, Operation<Void> original) {
        if (!obsidia$isLocalPlayerLocked())
            original.call(narrator, message);
    }

    /**
     * Tells whether the local player, who just got on a vehicle, is locked on it.
     *
     * @return {@code true} for a locked passenger
     */
    @Unique
    private static boolean obsidia$isLocalPlayerLocked() {
        Minecraft minecraft = Minecraft.getInstance();

        return minecraft.player != null && LockedPassengers.isLocked(minecraft.player);
    }
}
