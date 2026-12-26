package dev.artorias.obsidia.torture.client.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a creative player whose hands are tied ({@link Prisons#isTied}) from changing its inventory in the inventory tab
 * of the creative screen. The other tabs still give items, also into the hotbar shown below them.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private CreativeModeInventoryScreenMixin() {
    }

    /**
     * Drops a click in the inventory tab. Runs once per click.
     *
     * @param slot   the clicked slot, or {@code null}
     * @param slotId index of the slot
     * @param button button of the click
     * @param type   kind of the click
     * @param info   callback of the injection, cancelled in that tab for a player with tied hands
     */
    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void obsidia$keepItems(@Nullable Slot slot, int slotId, int button, ClickType type, CallbackInfo info) {
        Minecraft minecraft = Minecraft.getInstance();

        if (((CreativeModeInventoryScreen) (Object) this).isInventoryOpen() && minecraft.player != null && Prisons.isTied(minecraft.player))
            info.cancel();
    }
}
