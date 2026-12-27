package dev.artorias.obsidia.core.client.mixin;

import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Client accessor of the message above the hotbar, which vanilla keeps private.
 */
@Mixin(Gui.class)
public interface GuiAccessor {
    /**
     * Returns the message above the hotbar.
     *
     * @return the last message, also after it faded, or {@code null} if there was none
     */
    @Accessor("overlayMessageString")
    @Nullable Component obsidia$getOverlayMessage();

    /**
     * Returns how long the message above the hotbar still shows.
     *
     * @return the time left in ticks, not positive after it faded
     */
    @Accessor("overlayMessageTime")
    int obsidia$getOverlayMessageTime();
}
