package dev.artorias.obsidia.core.neoforge.mixin;

import dev.artorias.obsidia.core.neoforge.ServerEntityLoads;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells {@link ServerEntityLoads} about every entity a server level starts to track.
 */
@Mixin(targets = "net.minecraft.server.level.ServerLevel$EntityCallbacks")
public abstract class ServerEntityCallbacksMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerEntityCallbacksMixin() {
    }

    /**
     * Passes the entity on once the level tracks it.
     *
     * @param entity the entity
     * @param info   callback of the injection, unused
     */
    @Inject(method = "onTrackingStart(Lnet/minecraft/world/entity/Entity;)V", at = @At("TAIL"))
    private void obsidia$load(Entity entity, CallbackInfo info) {
        ServerEntityLoads.fire(entity);
    }
}
