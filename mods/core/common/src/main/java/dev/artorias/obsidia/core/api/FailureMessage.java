package dev.artorias.obsidia.core.api;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

/**
 * Tells one player why an action failed: a red message above the hotbar (action bar) and a failure click, both only
 * for that player, the same feedback siege weapons give. Called on the server, where the message and the
 * sound are one vanilla packet each, or on the client of that player, where nothing is sent. While a container screen is
 * open the client draws the message above its window.
 */
public final class FailureMessage {
    private static final float SOUND_VOLUME = 1.0F;
    private static final float SOUND_PITCH = 1.2F;

    /**
     * Prevents instantiation; the class only holds a static helper.
     */
    private FailureMessage() {
    }

    /**
     * Shows a failure message to a player.
     *
     * @param player the player to tell
     * @param key    translation key of the message
     */
    public static void show(Player player, String key) {
        player.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.RED), true);
        player.playNotifySound(SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, SOUND_VOLUME, SOUND_PITCH);
    }
}
