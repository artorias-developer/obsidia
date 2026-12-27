package dev.artorias.obsidia.siege.client.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.artorias.obsidia.siege.client.ObsidiaSiegeClient;
import dev.artorias.obsidia.siege.client.hud.SiegeWeaponHints;
import dev.artorias.obsidia.siege.entity.projectile.ThrownPassengerEntity;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.GameNarrator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Mixin into the client packet listener that hides the vanilla "press sneak to dismount" hint for a player thrown by a
 * catapult, who cannot get off the {@link ThrownPassengerEntity} in the air, and its text for one who got on a siege weapon,
 * where {@link SiegeWeaponHints} names the key unless they are switched off; the narrator still says it there.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ClientPacketListenerMixin() {
    }

    /**
     * Skips the dismount hint above the hotbar when the local player has just got on a siege weapon with the hints of the mod on or been put on a
     * carrier.
     *
     * @param gui     the in-game HUD
     * @param message the dismount hint
     * @param animate whether the message is animated
     * @return whether the hint is shown
     */
    @WrapWithCondition(
            method = "handleSetEntityPassengersPacket",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;setOverlayMessage(Lnet/minecraft/network/chat/Component;Z)V")
    )
    private boolean obsidia$hideDismountHint(Gui gui, Component message, boolean animate) {
        Minecraft minecraft = Minecraft.getInstance();

        return !obsidia$isThrown() && !(ObsidiaSiegeClient.CONFIG.get().hints && minecraft.player != null
                && minecraft.player.getVehicle() instanceof SiegeWeaponEntity);
    }

    /**
     * Skips narrating the dismount hint when the local player has just been put on a carrier.
     *
     * @param narrator the narrator
     * @param message  the dismount hint
     * @return whether the hint is narrated
     */
    @WrapWithCondition(
            method = "handleSetEntityPassengersPacket",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/GameNarrator;sayNow(Lnet/minecraft/network/chat/Component;)V")
    )
    private boolean obsidia$hideThrownDismountNarration(GameNarrator narrator, Component message) {
        return !obsidia$isThrown();
    }

    /**
     * Checks whether the local player rides a carrier thrown by a catapult.
     *
     * @return whether the local player's vehicle is a {@link ThrownPassengerEntity}
     */
    @Unique
    private static boolean obsidia$isThrown() {
        Minecraft minecraft = Minecraft.getInstance();

        return minecraft.player != null && minecraft.player.getVehicle() instanceof ThrownPassengerEntity;
    }
}
