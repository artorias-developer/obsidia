package dev.artorias.obsidia.siege.client.mixin;

import dev.artorias.obsidia.siege.entity.siege.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client mixin into {@code AbstractClientPlayer} that zooms the view while the player operates a siege weapon.
 */
@Mixin(AbstractClientPlayer.class)
public abstract class AbstractClientPlayerMixin {
    @Unique
    private static final float OBSIDIA$ZOOM_FOV_MODIFIER = 0.85F;

    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private AbstractClientPlayerMixin() {
    }

    /**
     * Zooms the view while mounted on a siege weapon, the same amount as a fully drawn bow (FOV x0.85),
     * respecting the "FOV Effects" accessibility slider.
     *
     * @param info callback holding the vanilla FOV modifier, replaced with the zoomed value
     */
    @Inject(method = "getFieldOfViewModifier", at = @At("RETURN"), cancellable = true)
    private void obsidia$siegeWeaponZoom(CallbackInfoReturnable<Float> info) {
        AbstractClientPlayer self = (AbstractClientPlayer) (Object) this;

        if (self.getVehicle() instanceof SiegeWeaponEntity) {
            float effectScale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();

            info.setReturnValue(info.getReturnValueF() * Mth.lerp(effectScale, 1.0F, OBSIDIA$ZOOM_FOV_MODIFIER));
        }
    }
}
