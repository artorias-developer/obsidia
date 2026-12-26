package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import dev.artorias.obsidia.torture.capture.WornShackles;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Lets worn shackles leave the boots slot only with their key or a picked lock ({@link WornShackles}), in every menu that
 * shows the slot, and keeps a player whose hands are tied ({@link Prisons#isTied}) from moving any item.
 */
@Mixin(AbstractContainerMenu.class)
public abstract class AbstractContainerMenuMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private AbstractContainerMenuMixin() {
    }

    /**
     * Takes a click on worn shackles, one that puts them on a searched prisoner, or any of a player with tied hands away
     * from vanilla; the tabs of the creative screen, which click here too, stay free, its inventory tab is closed by the
     * client. Runs once per click on both sides.
     *
     * @param slotId index of the clicked slot
     * @param button button of the click, or the hotbar slot of a swap
     * @param type   kind of the click
     * @param player the clicking player
     * @param info   callback of the injection, cancelled for such a click
     */
    @Inject(method = "clicked", at = @At("HEAD"), cancellable = true)
    private void obsidia$clickWornShackles(int slotId, int button, ClickType type, Player player, CallbackInfo info) {
        if (Prisons.isTied(player) && !player.isCreative() || WornShackles.onClicked((AbstractContainerMenu) (Object) this, slotId, button, type, player))
            info.cancel();
    }
}
