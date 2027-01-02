package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.client.hud.SiegeWeaponHud;
import dev.artorias.obsidia.siege.client.siege.OutsideControls;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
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

/**
 * Client mixin into the in-game HUD: while the local player operates a siege weapon the hotbar becomes the ammo bar,
 * the food bar is replaced by the weapon health and the crosshair shows the reload.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private GuiMixin() {
    }

    /**
     * Replaces the hotbar with the ammo bar while operating a siege weapon.
     *
     * @param graphics     GUI graphics to draw with
     * @param deltaTracker frame timing, provides the partial tick
     * @param info         callback used to cancel the vanilla hotbar
     */
    @Inject(method = "renderItemHotbar", at = @At("HEAD"), cancellable = true)
    private void obsidia$renderAmmoBar(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo info) {
        SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

        if (weapon != null && this.minecraft.player != null) {
            SiegeWeaponHud.renderAmmoBar(graphics, this.minecraft.player, weapon, deltaTracker.getGameTimeDeltaPartialTick(false));
            info.cancel();
        }
    }

    /**
     * Replaces the vanilla crosshair with the reload crosshair while operating an armed siege weapon; an unarmed one
     * (the mantlet) keeps the vanilla crosshair. Without operating one, it is shown while aiming at a weapon that is being
     * drawn ({@link OutsideControls#getDrawingWeapon()}). Like vanilla, it is drawn only in first person.
     *
     * @param graphics     GUI graphics to draw with
     * @param deltaTracker frame timing, provides the partial tick
     * @param info         callback used to cancel the vanilla crosshair
     */
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void obsidia$renderReloadCrosshair(GuiGraphics graphics, DeltaTracker deltaTracker, CallbackInfo info) {
        SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

        if (weapon == null)
            weapon = OutsideControls.getDrawingWeapon();

        if (weapon == null || !weapon.getProperties().armed())
            return;

        if (this.minecraft.options.getCameraType().isFirstPerson())
            SiegeWeaponHud.renderReloadCrosshair(graphics, weapon, deltaTracker.getGameTimeDeltaPartialTick(false));

        info.cancel();
    }

    /**
     * Hides the food bar while operating a siege weapon, the weapon health is drawn there instead.
     *
     * @param graphics GUI graphics passed by vanilla, unused
     * @param player   player whose food would be drawn, unused
     * @param y        vertical position of the food bar, unused
     * @param x        horizontal position of the food bar, unused
     * @param info     callback used to cancel the vanilla food bar
     */
    @Inject(method = "renderFood", at = @At("HEAD"), cancellable = true)
    private void obsidia$hideFood(GuiGraphics graphics, Player player, int y, int x, CallbackInfo info) {
        if (SiegeWeaponControls.getOperatedWeapon() != null)
            info.cancel();
    }

    /**
     * Draws the siege weapon health where vanilla draws mount health. Vanilla draws nothing itself here,
     * since a siege weapon is not a living entity.
     *
     * @param graphics GUI graphics to draw with
     * @param info     callback of the injected method, never cancelled
     */
    @Inject(method = "renderVehicleHealth", at = @At("HEAD"))
    private void obsidia$renderWeaponHealth(GuiGraphics graphics, CallbackInfo info) {
        SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

        if (weapon != null)
            SiegeWeaponHud.renderHealth(graphics, weapon);
    }
}
