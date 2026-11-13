package dev.artorias.obsidia.client.mixin;

import dev.artorias.obsidia.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Inventory.class)
public abstract class InventoryMixin {
	@Shadow
	@Final
	public Player player;

	/**
	 * While operating a siege weapon the mouse wheel scrolls the ammo bar instead of the hotbar.
	 */
	@Inject(method = "swapPaint", at = @At("HEAD"), cancellable = true)
	private void obsidia$scrollAmmoBar(double direction, CallbackInfo ci) {
		if (this.player.getVehicle() instanceof SiegeWeaponEntity) {
			SiegeWeaponControls.scroll(direction);
			ci.cancel();
		}
	}
}
