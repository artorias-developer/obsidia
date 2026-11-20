package dev.artorias.obsidia.siege.mixin;

import dev.artorias.obsidia.siege.entity.EntangledEntity;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Common mixin into entities: an entangled living entity cannot get on anything (mounts, boats, minecarts, siege
 * weapons), on every side. Forced riding (commands) skips the check like every vanilla one.
 */
@Mixin(Entity.class)
public abstract class EntityMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private EntityMixin() {
    }

    /**
     * Refuses riding anything while the entity is entangled.
     *
     * @param vehicle entity it wants to ride, unused
     * @param info    callback info, set to false for an entangled entity
     */
    @Inject(method = "canRide", at = @At("HEAD"), cancellable = true)
    private void obsidia$noEntangledRiding(Entity vehicle, CallbackInfoReturnable<Boolean> info) {
        if ((Object) this instanceof EntangledEntity entangled && entangled.obsidia$isEntangled())
            info.setReturnValue(false);
    }
}
