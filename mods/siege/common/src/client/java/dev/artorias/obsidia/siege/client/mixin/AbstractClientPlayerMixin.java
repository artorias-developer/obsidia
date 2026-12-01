package dev.artorias.obsidia.siege.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.artorias.obsidia.siege.entity.siege.base.SiegeWeaponEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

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
     * @param modifier the FOV modifier vanilla and other mods computed
     * @return the modifier zoomed while mounted on a siege weapon, otherwise unchanged
     */
    @ModifyReturnValue(method = "getFieldOfViewModifier", at = @At("RETURN"))
    private float obsidia$siegeWeaponZoom(float modifier) {
        if (!(((AbstractClientPlayer) (Object) this).getVehicle() instanceof SiegeWeaponEntity))
            return modifier;

        float effectScale = Minecraft.getInstance().options.fovEffectScale().get().floatValue();

        return modifier * Mth.lerp(effectScale, 1.0F, OBSIDIA$ZOOM_FOV_MODIFIER);
    }
}
