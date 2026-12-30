package dev.artorias.obsidia.torture.mixin;

import dev.artorias.obsidia.torture.capture.Prisons;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Lays the drops of a prisoner dying in a guillotine or an iron maiden inside it before they are sent to clients
 * ({@link Prisons#placeDrop}).
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelMixin {
    /**
     * Never called: Mixin does not instantiate mixin classes, it merges their members into the target class.
     */
    private ServerLevelMixin() {
    }

    /**
     * Moves a drop of such a prisoner before the level adds it.
     *
     * @param entity the entity being added
     * @param info   callback of the injected method, unused
     */
    @Inject(method = "addFreshEntity", at = @At("HEAD"))
    private void obsidia$placePrisonerDrop(Entity entity, CallbackInfoReturnable<Boolean> info) {
        Prisons.placeDrop(entity);
    }
}
