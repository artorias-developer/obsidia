package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Client mixin into the player inventory that turns mouse wheel scrolling into ammo bar scrolling while the player
 * operates a siege weapon.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin {
    /**
     * Owner of the inventory, shadowed from the target class.
     */
    @Shadow
    @Final
    public Player player;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private InventoryMixin() {
    }

    /**
     * While operating a siege weapon the mouse wheel scrolls the ammo bar instead of the hotbar.
     *
     * @param direction scroll amount from the mouse wheel; its sign gives the direction
     * @param info      callback used to cancel the vanilla hotbar scroll
     */
    @Inject(method = "swapPaint", at = @At("HEAD"), cancellable = true)
    private void obsidia$scrollAmmoBar(double direction, CallbackInfo info) {
        if (this.player.getVehicle() instanceof SiegeWeaponEntity) {
            SiegeWeaponControls.scroll(direction);
            info.cancel();
        }
    }
}
