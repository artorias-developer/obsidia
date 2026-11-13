package dev.artorias.obsidia.client.mixin;

import dev.artorias.obsidia.client.hud.SiegeWeaponHud;
import dev.artorias.obsidia.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	/**
	 * Replaces the hotbar with the ammo bar while operating a siege weapon.
	 */
	@Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
	private void obsidia$renderAmmoBar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo ci) {
		SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

		if (weapon != null && this.minecraft.player != null) {
			SiegeWeaponHud.renderAmmoBar(graphics, this.minecraft.player, weapon);
			ci.cancel();
		}
	}

	/**
	 * Hides the food bar while operating a siege weapon, the weapon health is drawn there instead.
	 */
	@Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
	private void obsidia$hideFood(GuiGraphics graphics, Player player, int y, int x, CallbackInfo ci) {
		if (SiegeWeaponControls.getOperatedWeapon() != null)
			ci.cancel();
	}

	/**
	 * Draws the siege weapon health where vanilla draws mount health. Vanilla draws nothing itself here,
	 * since a siege weapon is not a living entity.
	 */
	@Inject(method = "renderVehicleHealth", at = @At("HEAD"))
	private void obsidia$renderWeaponHealth(GuiGraphics graphics, CallbackInfo ci) {
		SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

		if (weapon != null)
			SiegeWeaponHud.renderHealth(graphics, weapon);
	}
}
