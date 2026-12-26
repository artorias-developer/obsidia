package dev.artorias.obsidia.torture.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.torture.capture.Sacks;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Keeps the sack on the head of a player who cannot take it off ({@link Sacks#isStuck}) in their own inventory, like
 * vanilla keeps armor with the curse of binding on.
 */
@Mixin(targets = "net.minecraft.world.inventory.InventoryMenu$1")
public abstract class ArmorSlotMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ArmorSlotMixin() {
    }

    /**
     * Refuses to take a stuck sack out of the slot. Asked only when the slot is clicked.
     *
     * @param canPickup vanilla's answer
     * @param player    the player clicking in their own inventory
     * @return {@code false} for a stuck sack, otherwise vanilla's answer
     */
    @ModifyReturnValue(method = "mayPickup", at = @At("RETURN"))
    private boolean obsidia$keepSack(boolean canPickup, Player player) {
        return canPickup && !Sacks.isStuck(player, ((Slot) (Object) this).getItem());
    }
}
