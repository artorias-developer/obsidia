package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.client.hud.SiegeWeaponHud;
import dev.artorias.obsidia.siege.client.siege.OutsideControls;
import dev.artorias.obsidia.siege.client.siege.SiegeWeaponControls;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Slice;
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
     * @param partialTick partial tick of the frame
     * @param graphics    GUI graphics to draw with
     * @param info        callback used to cancel the vanilla hotbar
     */
    @Inject(method = "renderHotbar", at = @At("HEAD"), cancellable = true)
    private void obsidia$renderAmmoBar(float partialTick, GuiGraphics graphics, CallbackInfo info) {
        SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

        if (weapon != null && this.minecraft.player != null) {
            SiegeWeaponHud.renderAmmoBar(graphics, this.minecraft.player, weapon, partialTick);
            info.cancel();
        }
    }

    /**
     * Replaces the vanilla crosshair with the reload crosshair while operating an armed siege weapon; an unarmed one
     * (the mantlet) keeps the vanilla crosshair. Without operating one, it is shown while aiming at a weapon that is being
     * drawn ({@link OutsideControls#getDrawingWeapon()}). Like vanilla, it is drawn only in first person.
     *
     * @param graphics GUI graphics to draw with
     * @param info     callback used to cancel the vanilla crosshair
     */
    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void obsidia$renderReloadCrosshair(GuiGraphics graphics, CallbackInfo info) {
        SiegeWeaponEntity weapon = SiegeWeaponControls.getOperatedWeapon();

        if (weapon == null)
            weapon = OutsideControls.getDrawingWeapon();

        if (weapon == null || !weapon.getProperties().armed())
            return;

        if (this.minecraft.options.getCameraType().isFirstPerson())
            SiegeWeaponHud.renderReloadCrosshair(graphics, weapon, this.minecraft.getFrameTime());

        info.cancel();
    }

    /**
     * Hides the food bar while operating a siege weapon, the weapon health is drawn there instead. This version draws
     * the food icons inside the player health method, so only those icons are skipped and the air bubbles keep their
     * place above the food bar.
     *
     * @param graphics GUI graphics to draw with
     * @param texture  texture of the icon
     * @param x        left edge of the icon
     * @param y        top edge of the icon
     * @param u        left edge of the icon in the texture
     * @param v        top edge of the icon in the texture
     * @param width    width of the icon
     * @param height   height of the icon
     * @param original the vanilla icon call
     */
    @WrapOperation(
            method = "renderPlayerHealth",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"),
            slice = @Slice(
                    from = @At(value = "CONSTANT", args = "stringValue=food"),
                    to = @At(value = "CONSTANT", args = "stringValue=air")
            )
    )
    private void obsidia$hideFood(GuiGraphics graphics, ResourceLocation texture, int x, int y, int u, int v, int width,
                                  int height, Operation<Void> original) {
        if (SiegeWeaponControls.getOperatedWeapon() == null)
            original.call(graphics, texture, x, y, u, v, width, height);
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
