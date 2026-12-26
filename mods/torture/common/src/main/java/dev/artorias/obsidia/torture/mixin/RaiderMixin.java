package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.raid.Raider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a raider held by a prison block that binds the hands ({@link Prisons#isHeld}) from taking the banner of a fallen
 * leader, which it does past the usual picking up of mobs.
 */
@Mixin(Raider.class)
public abstract class RaiderMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private RaiderMixin() {
    }

    /**
     * Leaves the item lying. Runs only when a raider would pick something up.
     *
     * @param item the item, unused
     * @param info callback of the injection, cancelled for a held raider
     */
    @Inject(method = "pickUpItem", at = @At("HEAD"), cancellable = true)
    private void obsidia$bindHands(ItemEntity item, CallbackInfo info) {
        if (Prisons.isHeld((Raider) (Object) this))
            info.cancel();
    }
}
